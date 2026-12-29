package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.SdkService;
import com.homework.plugin.service.shared.PlatformAddressService;
import com.homework.plugin.task.CourseJdk;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.BusyFlag;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.projectRoots.JavaSdk;
import com.intellij.openapi.projectRoots.ProjectJdkTable;
import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.projectRoots.SdkModificator;
import com.intellij.openapi.projectRoots.impl.SdkVersionUtil;
import com.intellij.openapi.roots.OrderRootType;
import com.intellij.openapi.roots.ProjectRootManager;
import com.intellij.openapi.util.SystemInfo;
import com.intellij.util.io.HttpRequests;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.io.FilenameUtils;
import org.jetbrains.jps.model.java.JdkVersionDetector.JdkVersionInfo;

public class JavaSdkService implements SdkService {
   private static final int REQUIRED_JDK_FEATURE_VERSION = 25;
   private static final int DOWNLOAD_CONNECT_TIMEOUT_MILLIS = 30000;
   private static final int DOWNLOAD_READ_TIMEOUT_MILLIS = 60000;
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private static final BusyFlag jdkDownloading = new BusyFlag();
   private static final String RETRY_KEY = "jdk.setup.interrupted";
   private static final String NATIVE_KEY = "jdk.native.offer";
   private static final AtomicBoolean nativeJdkAccepted = new AtomicBoolean();

   @Override
   public void setUpSdk(Project project) {
      setUpInOrder(
         ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).courseNeedsJdk(),
         this::sweepJdkLeftovers,
         () -> this.setUpJdk(project),
         this::withoutJdk,
         () -> this.checkGameEngine(project)
      );
   }

   static void setUpInOrder(boolean jdkNeeded, Runnable sweep, Runnable jdk, Runnable withoutJdk, Runnable engine) {
      sweep.run();
      if (jdkNeeded) {
         jdk.run();
      } else {
         withoutJdk.run();
      }

      engine.run();
   }

   private void withoutJdk() {
      this.LOG.log(Level.INFO, "The course has no Java: the JDK is not set up, the project SDK is left as it is");
      PluginNotifications.expire("jdk.setup.interrupted");
      PluginNotifications.expire("jdk.native.offer");
      CorrettoState.setSkippedByCourse(true);
   }

   @Override
   public void checkGameEngine(Project project) {
      this.sweepJdkLeftovers();

      try {
         GameEngineSdk.check(
            project,
            sdkName(),
            (url, dir, indicator) -> this.download(url, ".game-engine-", ".part", indicator, dir),
            ((PlatformAddressService)ApplicationManager.getApplication().getService(PlatformAddressService.class)).baseUrl()
               + "/downloads/ide/desktop-game-engine.jar",
            () -> this.getLibFilesPath().resolve("game-engine.jar"),
            this.LOG
         );
      } catch (Exception failure) {
         Failures.logUnlessCancelled(this.LOG, "Error while checking the game engine", failure);
      }
   }

   @Override
   public void beforeCourseSdkRemoved() {
      this.sweepJdkLeftovers();
   }

   private void sweepJdkLeftovers() {
      try {
         CorrettoState.sweepOnce(this::getSdksFilePath, sdkName(), this.LOG);
      } catch (Exception failure) {
         Failures.logUnlessCancelled(this.LOG, "Error while removing JDK setup leftovers", failure);
      }
   }

   private static String sdkName() {
      return ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("sdk.name");
   }

   private void setUpJdk(Project project) {
      String sdkName = sdkName();
      ProjectRootManager rootManager = ProjectRootManager.getInstance(project);
      CorrettoChoice.decide(
         this.brandVerdict(project, sdkName, rootManager),
         nativeJdkAccepted.get(),
         CorrettoState.nativeOfferMuted(),
         () -> this.offerNativeJdk(project),
         () -> this.installJdk(project, sdkName, rootManager)
      );
   }

   private CorrettoChoice.Verdict brandVerdict(Project project, String sdkName, ProjectRootManager rootManager) {
      Sdk current = rootManager.getProjectSdk();
      if (current != null && current.getName().equals(sdkName) && this.needUpdateSdk(project) == CorrettoChoice.Verdict.KEEP) {
         return CorrettoChoice.Verdict.KEEP;
      }

      for (Sdk jdk : ProjectJdkTable.getInstance().getAllJdks()) {
         if (jdk.getName().equals(sdkName)) {
            ApplicationManager.getApplication().runWriteAction(() -> rootManager.setProjectSdk(jdk));
            CorrettoChoice.Verdict verdict = this.needUpdateSdk(project);
            if (verdict != CorrettoChoice.Verdict.REINSTALL) {
               return verdict;
            }
         }
      }

      return CorrettoChoice.Verdict.REINSTALL;
   }

   private void installJdk(Project project, String sdkName, ProjectRootManager rootManager) {
      CorrettoChoice.Retry retry = this.retryReason(project);
      String brandHome = CorrettoState.brandHome(CorrettoState.entriesOf(ProjectJdkTable.getInstance().getAllJdks()), sdkName);
      long downloadTicket = jdkDownloading.tryAcquire();
      if (downloadTicket != 0L) {
         boolean[] handedOverToWriteAction = new boolean[]{false};

         try {
            ProgressManager.getInstance()
               .runProcessWithProgressSynchronously(
                  () -> {
                     ProgressIndicator progressIndicator = ProgressManager.getInstance().getProgressIndicator();
                     progressIndicator.setFraction(0.15);
                     progressIndicator.setText("Downloading JDK");
                     progressIndicator.setText2("Downloading in progress...");
                     CorrettoInstaller installer = new CorrettoInstaller(
                        (url, prefix, suffix, dir) -> this.download(url, prefix, suffix, progressIndicator, dir),
                        this.getSdksFilePath(),
                        CorrettoChoice.Machine.current(),
                        home -> SdkVersionUtil.getJdkVersionInfo(home.toString()),
                        ProgressManager::checkCanceled,
                        this.LOG
                     );
                     Path jdkHome = installer.install(brandHome, CorrettoState.lastBrandHome());
                     progressIndicator.setFraction(0.9);
                     ApplicationManager.getApplication().invokeLater(() -> {
                        ApplicationManager.getApplication().runWriteAction(() -> {
                           try {
                              Sdk pluginSDK = this.createSdk(sdkName, homeOrFail(jdkHome).toString());
                              SdkModificator sdkModificator = pluginSDK.getSdkModificator();
                              sdkModificator.setVersionString("25");
                              sdkModificator.commitChanges();
                              ProjectJdkTable jdkTable = ProjectJdkTable.getInstance();
                              this.retire(CorrettoState.lastBrandHome(), jdkHome);
                              Sdk brandSdk = inPlace(CorrettoChoice.replaceInTable(jdkTable::getAllJdks, pluginSDK, previous -> {
                                 this.retire(previous.getHomePath(), jdkHome);
                                 jdkTable.removeJdk(previous);
                              }, jdkTable::addJdk), pluginSDK);
                              this.rememberBrandHome(brandSdk.getHomePath());
                              rootManager.setProjectSdk(brandSdk);
                              PluginNotifications.expire("jdk.setup.interrupted");
                              PluginNotifications.expire("jdk.native.offer");
                              CorrettoState.setNativeOfferMuted(false);
                              CorrettoState.setSkippedByCourse(false);
                           } catch (Exception failure) {
                              Failures.logUnlessCancelled(this.LOG, "Error during SDK setting", failure);
                              this.offerRetry(project, retry);
                           } finally {
                              jdkDownloading.release(downloadTicket);
                           }
                        });
                        this.checkGameEngine(project);
                     }, PluginUnload.EXPIRED);
                     handedOverToWriteAction[0] = true;
                  },
                  "Setting Up environment",
                  true,
                  project
               );
         } finally {
            if (!handedOverToWriteAction[0]) {
               this.LOG.log(Level.SEVERE, "JDK download did not reach the SDK setup; the flag is released");
               jdkDownloading.release(downloadTicket);
            }
         }

         if (!handedOverToWriteAction[0]) {
            this.offerRetry(project, retry);
         }
      }
   }

   private void retire(String oldHome, Path freshHome) {
      try {
         CorrettoState.retire(CorrettoChoice.Machine.current().os(), this.getSdksFilePath(), oldHome, freshHome, this.LOG);
      } catch (Exception failure) {
         Failures.logUnlessCancelled(this.LOG, "Error while remembering the previous JDK", failure);
      }
   }

   private void rememberBrandHome(String home) {
      try {
         CorrettoState.rememberBrandHome(home);
      } catch (Exception failure) {
         Failures.logUnlessCancelled(this.LOG, "Error while remembering the course JDK", failure);
      }
   }

   static String retryTitleKey(CorrettoChoice.Retry retry) {
      return switch (retry) {
         case NOT_INSTALLED -> "jdk.setup.interrupted.title";
         case OUTDATED -> "jdk.setup.interrupted.title.outdated";
         case NOT_NATIVE -> "jdk.native.failed.title";
         case FOR_COURSE -> "jdk.setup.interrupted.title";
      };
   }

   static String retryTextKey(CorrettoChoice.Retry retry) {
      return switch (retry) {
         case NOT_INSTALLED -> "jdk.setup.interrupted";
         case OUTDATED -> "jdk.setup.interrupted.outdated";
         case NOT_NATIVE -> "jdk.native.failed";
         case FOR_COURSE -> "jdk.setup.needed";
      };
   }

   private CorrettoChoice.Retry retryReason(Project project) {
      Sdk sdk = project.isDisposed() ? null : ProjectRootManager.getInstance(project).getProjectSdk();
      JdkVersionInfo info = null;

      try {
         if (sdk != null && sdk.getHomePath() != null) {
            info = SdkVersionUtil.getJdkVersionInfo(sdk.getHomePath());
         }
      } catch (Exception e) {
         this.LOG.log(Level.INFO, "Project SDK version is unreadable", e);
      }

      return CorrettoChoice.retry(sdk != null, info, 25, CorrettoChoice.Machine.current());
   }

   private void offerRetry(Project project, CorrettoChoice.Retry retry) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginNotifications.offerOnce(
         "jdk.setup.interrupted",
         localizer.getString(retryTitleKey(retry)),
         localizer.getString(retryTextKey(retry)),
         localizer.getString("jdk.setup.retry"),
         () -> {
            if (!project.isDisposed()) {
               this.setUpSdk(project);
            }
         }
      );
   }

   private void offerNativeJdk(Project project) {
      this.LOG.log(Level.INFO, "Project SDK is an x86_64 JDK on Apple Silicon; offering the native one");
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginNotifications.warnOnce(
         "jdk.native.offer",
         localizer.getString("jdk.native.offer.title"),
         localizer.getString("jdk.native.offer"),
         List.of(
            new PluginNotifications.Button(localizer.getString("jdk.native.offer.install"), () -> {
               nativeJdkAccepted.set(true);
               if (!project.isDisposed()) {
                  this.setUpSdk(project);
               }
            }, true),
            new PluginNotifications.Button(localizer.getString("jdk.native.offer.later"), () -> {}, true),
            new PluginNotifications.Button(localizer.getString("jdk.native.offer.mute"), () -> {
               CorrettoState.setNativeOfferMuted(true);
               this.LOG.log(Level.INFO, "JDK for Apple Silicon offer muted by the student");
            }, true)
         )
      );
   }

   private CorrettoChoice.Verdict needUpdateSdk(Project project) {
      try {
         ProjectRootManager rootManager = ProjectRootManager.getInstance(project);
         if (rootManager.getProjectSdk() != null && rootManager.getProjectSdk().getHomePath() != null) {
            JdkVersionInfo info = SdkVersionUtil.getJdkVersionInfo(rootManager.getProjectSdk().getHomePath());
            if (info == null || info.version == null) {
               this.LOG.log(Level.INFO, "Project SDK version is unreadable; the SDK will be reinstalled");
            }

            CorrettoChoice.Verdict verdict = CorrettoChoice.verdict(info, 25, CorrettoChoice.Machine.current());
            if (verdict != CorrettoChoice.Verdict.KEEP && info != null && info.version != null) {
               this.LOG.log(Level.INFO, "Project SDK " + info + ": " + verdict);
            }

            return verdict;
         } else {
            return CorrettoChoice.Verdict.REINSTALL;
         }
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error during checking SDK", e);
         return CorrettoChoice.Verdict.KEEP;
      }
   }

   private static Path homeOrFail(Path jdkHome) throws IOException {
      if (jdkHome == null) {
         throw new IOException("No usable JDK on disk after the download");
      } else {
         return jdkHome;
      }
   }

   public Sdk createSdk(String sdkName, String sdkPath) {
      return JavaSdk.getInstance().createJdk(sdkName, sdkPath, true);
   }

   static void extractTarGz(Path archive, Path destination, Runnable checkCanceled) throws IOException {
      FileAttribute<?> permissions = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwxr-xr-x"));
      TarArchiveInputStream fin = new TarArchiveInputStream(new GzipCompressorInputStream(new FileInputStream(archive.toFile())));

      ArchiveEntry entry;
      try {
         while ((entry = fin.getNextEntry()) != null) {
            checkCanceled.run();
            if (!entry.isDirectory()) {
               Path currentFile = Path.of(FilenameUtils.concat(destination.toString(), entry.getName()));
               Files.createDirectories(currentFile.getParent(), permissions);
               if (!Files.exists(currentFile)) {
                  Files.createFile(currentFile, permissions);
               }

               try (FileOutputStream fos = new FileOutputStream(currentFile.toFile())) {
                  fin.transferTo(fos);
               }
            }
         }
      } catch (Throwable var13) {
         try {
            fin.close();
         } catch (Throwable var10) {
            var13.addSuppressed(var10);
         }

         throw var13;
      }

      fin.close();
   }

   private Path download(String url, String prefix, String suffix, ProgressIndicator indicator, Path dir) {
      Path tmp = null;

      try {
         if (dir != null) {
            Files.createDirectories(dir);
         }

         tmp = dir == null ? Files.createTempFile(prefix, suffix) : Files.createTempFile(dir, prefix, suffix);
         HttpRequests.request(url).productNameAsUserAgent().connectTimeout(30000).readTimeout(60000).saveToFile(tmp, indicator);
         long size = Files.size(tmp);
         if (size < 1024L) {
            this.LOG.log(Level.SEVERE, "Downloaded file too small: " + size + " bytes. URL: " + url);
            this.deleteQuietly(tmp);
            return null;
         } else {
            return tmp;
         }
      } catch (IOException e) {
         this.LOG.log(Level.SEVERE, "Failed to download file: " + url, e);
         this.deleteQuietly(tmp);
         return null;
      }
   }

   private void deleteQuietly(Path file) {
      if (file != null) {
         try {
            Files.deleteIfExists(file);
         } catch (IOException e) {
            this.LOG.log(Level.SEVERE, "Failed to delete temp file " + file, e);
         }
      }
   }

   public Path getSdksFilePath() {
      return SystemInfo.isMac
         ? Path.of(
            ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).getUserDir(),
            "Library",
            "Java",
            "JavaVirtualMachines"
         )
         : Path.of(
            ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class))
               .getProjectFilePath()
               .getParent()
               .getParent()
               .toString(),
            "sdk"
         );
   }

   public Path getLibFilesPath() {
      Path lib = Path.of(((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).getProjectFilePathAsString(), "lib");
      if (!Files.exists(lib)) {
         try {
            Files.createDirectories(lib);
         } catch (IOException e) {
            this.LOG.log(Level.SEVERE, "Error while creating directory " + lib, e);
         }
      }

      return lib;
   }

   @Override
   public void recheckCourseJdk(Project project) {
      try {
         if (project == null || project.isDisposed()) {
            return;
         }

         boolean projectHasSdk = ProjectRootManager.getInstance(project).getProjectSdk() != null;
         noticeInOrder(
            CourseJdk.notice(
               CourseJdk.enabled(),
               ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).courseNeedsJdk(),
               CorrettoState.skippedByCourse(),
               projectHasSdk,
               jdkDownloading.isBusy()
            ),
            this::withoutJdk,
            () -> this.offerJdkForCourse(project),
            this::forgetSkippedJdk
         );
      } catch (Exception failure) {
         Failures.logUnlessCancelled(this.LOG, "Error while checking the course JDK", failure);
      }
   }

   static void noticeInOrder(CourseJdk.Notice notice, Runnable withoutJdk, Runnable offer, Runnable forget) {
      if (notice == CourseJdk.Notice.WITHOUT_JDK) {
         withoutJdk.run();
      } else if (notice == CourseJdk.Notice.OFFER) {
         offer.run();
      } else if (notice == CourseJdk.Notice.FORGET_SKIP) {
         forget.run();
      }
   }

   private void forgetSkippedJdk() {
      this.LOG.log(Level.INFO, "The course needs a JDK and the project has one: the JDK skipped for a course without Java is forgotten");
      CorrettoState.setSkippedByCourse(false);
   }

   private void offerJdkForCourse(Project project) {
      this.LOG.log(Level.INFO, "The course needs a JDK, the project has none and it was skipped for a course without Java: offering it");
      this.offerRetry(project, CorrettoChoice.Retry.FOR_COURSE);
   }

   void offerJdkToRun(Project project) {
      this.offerRetry(project, CorrettoChoice.Retry.FOR_COURSE);
   }

   private static Sdk inPlace(Sdk standing, Sdk fresh) {
      if (standing != fresh) {
         SdkModificator modificator = standing.getSdkModificator();
         CorrettoChoice.copyInto(modificator, fresh, OrderRootType.getAllTypes());
         modificator.commitChanges();
      }

      return standing;
   }
}
