package com.homework.plugin.service;

import com.homework.plugin.client.dto.user.ProfessionName;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.PluginPlatformService;
import com.homework.plugin.service.lang.SdkService;
import com.homework.plugin.task.CourseJdk;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.StudentId;
import com.intellij.ide.impl.OpenProjectTask;
import com.intellij.ide.impl.ProjectUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.project.ex.ProjectManagerEx;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class PluginProjectService {
   private final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final PluginRegistry registry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private static final String userDir = System.getProperty("user.home");
   private static final String fileSeparator = System.getProperty("file.separator");
   private static final String rootDirectory = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
      .getProperty("project.root");
   private static final String projectName = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
      .getProperty("project.name");
   private static final String riderProjectName = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
      .getProperty("project.rider.name");
   private static final String springProjectName = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
      .getProperty("project.spring.name");

   private void prepareProject() {
      if (!this.isStudentKnown()) {
         this.LOG.log(Level.WARNING, "Course project not prepared: the student is not identified yet");
      } else {
         if (!this.isProjectExist()) {
            this.extractProject();
         }

         CourseVcsFiles.fixBeforeOpen(this.getProjectFilePath(), this.LOG);
      }
   }

   public boolean isStudentKnown() {
      return StudentId.isKnown(this.settings.getUserId());
   }

   private void extractProject() {
      String s = this.neededProjectName();
      InputStream inputStream = Objects.requireNonNull(this.getClass().getResourceAsStream("/project/" + s + ".zip"));

      try (ZipInputStream zis = new ZipInputStream(inputStream)) {
         this.extractZip(this.getProjectFilePath().getParent(), zis);
      } catch (IOException e) {
         this.LOG.log(Level.SEVERE, "Error while extracting project.", e);
      }
   }

   public ProjectTemplate.Repaired repairProjectFiles(LocalDateTime now) {
      Path folder = this.getProjectFilePath();

      ProjectTemplate.Repaired repaired;
      try (InputStream archive = this.getClass().getResourceAsStream("/project/" + this.neededProjectName() + ".zip")) {
         repaired = archive == null
            ? ProjectTemplate.Repaired.failed(new IOException("No project template " + this.neededProjectName()))
            : ProjectTemplate.repair(folder, ProjectTemplate.read(new ZipInputStream(archive)), ProjectBackup.copyOf(folder, now, x$0 -> Files.exists(x$0)));
      } catch (IOException | RuntimeException e) {
         repaired = ProjectTemplate.Repaired.failed(e);
      }

      CourseVcsFiles.repairClosed(folder, this.LOG);
      return repaired;
   }

   private String neededProjectName() {
      boolean isRider = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
            .getService(PluginPlatformService.class)
            .getPluginPlatform()
         == PluginPlatform.RIDER;
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      boolean isSpring = settings.getProfessionOrUnknown().toString().startsWith("SPRING");
      if (isRider) {
         return riderProjectName;
      } else {
         return isSpring ? springProjectName : projectName;
      }
   }

   public boolean isCurrentProjectEqualToNeeded(Project current) {
      if (current == null) {
         return false;
      }

      String path = current.getBasePath() != null ? current.getBasePath() : current.getProjectFilePath();
      return CourseProjectMatch.isOurs(current.getName(), path, this.neededProjectName(), this.settings.getUserId());
   }

   private Project findPluginProject() {
      Project[] openProjects = ProjectManager.getInstance().getOpenProjects();

      for (Project openProject : openProjects) {
         if (this.isCurrentProjectEqualToNeeded(openProject)) {
            return openProject;
         }
      }

      return null;
   }

   private void closeAllProjectsExceptPlugin() {
      ProjectManagerEx projectManager = ProjectManagerEx.getInstanceEx();
      ApplicationManager.getApplication().invokeAndWait(() -> {
         try {
            Project[] openProjects = projectManager.getOpenProjects();

            for (Project openProject : openProjects) {
               if (!this.isCurrentProjectEqualToNeeded(openProject)) {
                  projectManager.closeAndDispose(openProject);
               }
            }
         } catch (Exception e) {
            this.LOG.log(Level.SEVERE, "Error while project initiation.", e);
         }
      });
   }

   public void prepareProjectOrOfferToOpen() {
      if (this.foreignProjectsOpen() == 0) {
         this.prepareAndInitProject();
      } else {
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         String product = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("product.title");
         PluginNotifications.offer(
            product,
            String.format(localizer.getString("project.change.alert"), product, product),
            localizer.getString("project.open.action"),
            this::prepareAndInitProject
         );
      }
   }

   public int foreignProjectsOpen() {
      int foreign = 0;

      for (Project openProject : ProjectManager.getInstance().getOpenProjects()) {
         if (!this.isCurrentProjectEqualToNeeded(openProject)) {
            foreign++;
         }
      }

      return foreign;
   }

   public void prepareAndInitProject() {
      if (!this.isStudentKnown()) {
         this.LOG.log(Level.WARNING, "Course project not opened: the student is not identified yet");
      } else {
         Project pluginProject = this.findPluginProject();
         if (pluginProject != null && this.isProjectBelongToUser(pluginProject)) {
            this.closeAllProjectsExceptPlugin();

            try {
               this.registry.setCurrentProject(pluginProject);
               this.setUpSdk(this.registry.getCurrentProject());
            } catch (Exception e) {
               this.LOG.log(Level.SEVERE, "Error while setting up SDK.", e);
            }
         } else {
            Project opened = this.openCourseProject();
            if (opened == null) {
               return;
            }

            this.closeAllProjectsExceptPlugin();
         }
      }
   }

   private Project openCourseProject() {
      Project[] opened = new Project[1];

      try {
         ApplicationManager.getApplication().invokeAndWait(() -> {
            try {
               this.prepareProject();
               Project project = ProjectUtil.openOrImport(this.getProjectFilePath(), OpenProjectTask.build().withForceOpenInNewFrame(true));
               if (project == null) {
                  this.LOG.log(Level.SEVERE, "Course project was not opened: " + this.getProjectFilePathAsString());
                  this.warnProjectNotOpened();
                  return;
               }

               opened[0] = project;
               this.registry.setCurrentProject(project);
               PluginToolWindowManager.getInstance().initiateToolWindows();
               this.setUpSdk(project);
            } catch (Exception e) {
               Failures.logUnlessCancelled(this.LOG, "Error while project initiation.", e);
            }
         });
      } catch (ProcessCanceledException cancelled) {
         this.LOG.log(Level.WARNING, "Course project opening was cancelled");
      }

      return opened[0];
   }

   private void warnProjectNotOpened() {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      String product = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("product.title");
      PluginNotifications.warn(product, String.format(localizer.getString("project.open.failed"), this.getProjectFilePathAsString()));
   }

   private synchronized void setUpSdk(Project project) throws Exception {
      ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class)).getService(SdkService.class).setUpSdk(project);
   }

   public boolean courseNeedsJdk() {
      String course = ProfessionName.asSent(this.settings.getMeProfile());
      this.LOG.log(Level.INFO, CourseJdk.describe(course));
      return CourseJdk.needed(course);
   }

   public void recheckCourseJdk(Project project) {
      SdkService sdkService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class)).getService(SdkService.class);
      if (sdkService != null) {
         sdkService.recheckCourseJdk(project);
      }
   }

   public String getUserDir() {
      return userDir;
   }

   public Path getSourceFilesPath() {
      return Path.of(this.getProjectFilePathAsString(), "src");
   }

   public String getProjectFilePathAsString() {
      String userId = this.settings.getUserId();
      return userDir + fileSeparator + rootDirectory + fileSeparator + userId + fileSeparator + this.neededProjectName();
   }

   public String getTeacherIconsPathAsString() {
      return userDir + fileSeparator + rootDirectory + fileSeparator + "icons" + fileSeparator + "teacher";
   }

   public String getAvatarPathAsString() {
      String userId = this.settings.getUserId();
      return userDir + fileSeparator + rootDirectory + fileSeparator + userId + "/icons/avatar/";
   }

   public String getBigAvatarPathAsString() {
      String userId = this.settings.getUserId();
      return userDir + fileSeparator + rootDirectory + fileSeparator + userId + "/icons/avatar/big/";
   }

   public Path getProjectFilePath() {
      return Paths.get(this.getProjectFilePathAsString());
   }

   public void extractZip(Path dest, ZipInputStream zis) {
      try {
         ZipEntry ze = zis.getNextEntry();
         byte[] buffer = new byte[1024];

         while (ze != null) {
            Path filePath = Path.of(dest.toString(), ze.getName());
            if (ze.isDirectory()) {
               Files.createDirectories(filePath.getParent());
               if (!Files.exists(filePath)) {
                  Files.createDirectory(filePath);
               }
            } else if (!Files.exists(filePath)) {
               Files.createDirectories(filePath.getParent());
               Path file = Files.createFile(filePath);
               FileOutputStream fos = new FileOutputStream(file.toString());

               int len;
               while ((len = zis.read(buffer)) > 0) {
                  fos.write(buffer, 0, len);
               }

               fos.close();
               if (ExecutableFiles.shouldBeExecutable(filePath.getFileName().toString()) && !file.toFile().setExecutable(true, false)) {
                  this.LOG.log(Level.WARNING, "Cannot make executable: " + filePath.getFileName());
               }
            }

            ze = zis.getNextEntry();
         }
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while Unzipping to " + dest.toString(), e);
      }
   }

   private boolean isProjectExist() {
      return Files.exists(this.getProjectFilePath());
   }

   public boolean isProjectBelongToUser(Project project) {
      if (Objects.isNull(project)) {
         return false;
      }

      String path = project.getBasePath() != null ? project.getBasePath() : project.getProjectFilePath();
      return CourseProjectMatch.belongsToStudent(path, this.settings.getUserId());
   }
}
