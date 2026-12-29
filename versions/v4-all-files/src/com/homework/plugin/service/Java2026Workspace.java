package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.GradleLinkMarks;
import com.homework.plugin.service.lang.GradleProjects;
import com.homework.plugin.task.GradleExclusions;
import com.homework.plugin.task.GradleFolderScan;
import com.homework.plugin.task.GradleRecency;
import com.homework.plugin.task.Java2026Gradle;
import com.homework.plugin.task.Java2026Jackson;
import com.homework.plugin.task.Java2026WorkspacePlan;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.ProjectKeys;
import com.intellij.build.BuildContentManager;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ContentEntry;
import com.intellij.openapi.roots.ModifiableRootModel;
import com.intellij.openapi.roots.ModuleRootManager;
import com.intellij.openapi.roots.ModuleRootModificationUtil;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileManager;
import com.intellij.util.concurrency.AppExecutorUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

public final class Java2026Workspace {
   static final String WRAPPER_RESOURCE = "/gradle/java2026-wrapper.zip";
   static final String RECENT_KEY = "com.homework.plugin.java2026.gradleRecent";
   static final String REFUSED_KEY = "com.homework.plugin.java2026.gradleRefused";
   static final String EXCLUDED_KEY = "com.homework.plugin.java2026.gradleExcluded";
   static final String SYNC_BALLOON = "gradle.sync:";
   static final String TRUST_BALLOON = "gradle.trust";
   static final String IDE_BALLOON = "ide.java2026.too.old";
   static final long IMPORT_CHECK_MILLIS = GradleLinkMarks.IMPORT_MILLIS + TimeUnit.SECONDS.toMillis(1L);
   private static final AtomicBoolean IDE_WARNED = new AtomicBoolean();
   private static final Key<Java2026Workspace.Opening> LAST_OPENED = ProjectKeys.create("com.homework.plugin.java2026.lastOpened");
   private static final Key<Set<String>> UNEXCLUDED_THIS_RUN = ProjectKeys.create("com.homework.plugin.java2026.unexcludedThisRun");
   private final Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final ExecutorService queue = AppExecutorUtil.createBoundedApplicationPoolExecutor("JavaRush Java 2026", 1);
   private final AtomicBoolean trustAsked = new AtomicBoolean();
   private final AtomicBoolean switchLogged = new AtomicBoolean();
   private final AtomicReference<Java2026Workspace.JacksonDownload> jacksonDownload = new AtomicReference<>(Java2026Workspace.JacksonDownload.IDLE);

   public void taskOpened(Project project, Task task, Path taskFolder) {
      if (project != null && task != null && task.getKey() != null && taskFolder != null) {
         Java2026Workspace.Opening opening = new Java2026Workspace.Opening(task, task.getNormalizedKey(), taskFolder, System.nanoTime(), new AtomicBoolean());
         if (Java2026WorkspacePlan.isCurrent(task.getKey(), settings().getCurrentTaskKey())) {
            project.putUserData(LAST_OPENED, opening);
         }

         this.enqueue("the UTF-8 init script was not checked", () -> GradleUtf8InitScript.ensure(this.log));
         this.enqueue("the folder of " + opening.key() + " was not prepared", () -> this.prepare(project, opening));
      }
   }

   public void reconcile(Project project) {
      if (project != null) {
         this.enqueue("Gradle folders were not reconciled", () -> this.prepare(project, (Java2026Workspace.Opening)project.getUserData(LAST_OPENED)));
      }
   }

   public void syncEnded(Project project, String folderPath) {
      PluginNotifications.expire("gradle.sync:" + folderPath);
      this.reconcile(project);
      this.watchImport(project, folderPath);
   }

   private void watchImport(Project project, String folder) {
      GradleProjects gradle = GradleProjects.get();
      if (project != null && folder != null && gradle != null && gradle.isLinking(project, folder)) {
         AppExecutorUtil.getAppScheduledExecutorService()
            .schedule(
               () -> this.enqueue(
                  "the import of " + folder + " was not checked",
                  () -> {
                     GradleProjects now = GradleProjects.get();
                     PluginProjectService projects = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
                     if (!project.isDisposed()
                        && now != null
                        && projects != null
                        && projects.isCurrentProjectEqualToNeeded(project)
                        && now.isLinkLapsed(project, folder)) {
                        this.log.log(Level.INFO, "Java 2026: no import of " + folder + " in time after its sync, reconciling");
                        this.reconcile(project);
                     }
                  }
               ),
               IMPORT_CHECK_MILLIS,
               TimeUnit.MILLISECONDS
            );
      }
   }

   public void studentUnlinked(Project project, String folderPath) {
      if (project != null && folderPath != null) {
         this.enqueue("the refusal of " + folderPath + " was not remembered", () -> {
            if (this.rememberRefusal(project, folderPath, true)) {
               this.log.log(Level.INFO, "Java 2026: " + folderPath + " was unlinked by the student, it is not linked automatically any more");
            }

            this.prepare(project, (Java2026Workspace.Opening)project.getUserData(LAST_OPENED));
         });
      }
   }

   public void studentLinks(Project project, String folderPath) {
      if (project != null && folderPath != null) {
         this.enqueue("the refusal of " + folderPath + " was not withdrawn", () -> {
            if (this.rememberRefusal(project, folderPath, false)) {
               this.log.log(Level.INFO, "Java 2026: " + folderPath + " is linked by the student, it is linked automatically again");
            }

            this.putFirst(project, folderPath);
         });
      }
   }

   private void enqueue(String failure, Runnable work) {
      this.queue.execute(() -> {
         try {
            work.run();
         } catch (Exception e) {
            Failures.logUnlessCancelled(this.log, "Java 2026: " + failure, e);
         }
      });
   }

   private void prepare(Project project, Java2026Workspace.Opening opening) {
      this.logSwitchOnce();
      if (opening != null) {
         this.warnIfIdeTooOld(opening.key());
      }

      PluginProjectService projects = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
      boolean courseProject = projects != null && projects.isCurrentProjectEqualToNeeded(project);
      if (!project.isDisposed() && courseProject) {
         Path src = projects.getSourceFilesPath();

         Set<String> onDisk;
         try {
            onDisk = GradleFolderScan.managed(src);
         } catch (IOException e) {
            this.log.log(Level.INFO, "Java 2026: " + src + " is not readable, Gradle folders are left as is: " + e);
            return;
         }

         String key = opening == null ? null : opening.key();
         List<String> names = opening == null ? List.of() : this.namesIn(key, opening.folder());
         String srcPath = vfsPath(src);
         String currentFolder = opening == null ? null : vfsPath(opening.folder());
         GradleProjects gradle = GradleProjects.get();
         boolean gradleSupport = gradle != null;
         boolean enabled = Java2026Gradle.autoLinkEnabled();
         boolean trusted = ProjectTrust.trustedOrUnknown(project);
         boolean stillCurrent = opening != null && Java2026WorkspacePlan.isCurrent(opening.task().getKey(), settings().getCurrentTaskKey());
         boolean settled = Java2026WorkspacePlan.settled(
            opening != null && opening == project.getUserData(LAST_OPENED), stillCurrent, opening == null ? 0L : opening.currentForMillis()
         );
         Set<String> linked = gradleSupport ? gradle.linkedFolders(project) : Set.of();
         Set<String> linking = gradleSupport ? gradle.linkingFolders(project) : Set.of();
         Set<String> linkedThisRun = gradleSupport ? gradle.linkedThisRun(project) : Set.of();
         Set<String> stalledThisRun = gradleSupport ? gradle.stalledThisRun(project) : Set.of();
         Set<String> unlinkFailed = gradleSupport ? gradle.unlinkFailedThisRun(project) : Set.of();
         Set<String> withData = gradleSupport ? gradle.withProjectData(project) : null;
         Java2026Workspace.CourseModel model = courseModel(project);
         Set<String> managed = under(srcPath, onDisk);
         PropertiesComponent properties = PropertiesComponent.getInstance(project);
         List<String> recent = orEmpty(properties.getList("com.homework.plugin.java2026.gradleRecent"));
         Set<String> refused = new TreeSet<>(orEmpty(properties.getList("com.homework.plugin.java2026.gradleRefused")));
         Set<String> excludedByUs = new TreeSet<>(orEmpty(properties.getList("com.homework.plugin.java2026.gradleExcluded")));
         Set<String> unexcluded = Set.copyOf(unexcludedThisRun(project));
         Java2026WorkspacePlan.Snapshot snapshot = new Java2026WorkspacePlan.Snapshot(
            courseProject,
            enabled,
            gradleSupport,
            trusted,
            srcPath,
            key,
            currentFolder,
            names,
            stillCurrent,
            settled,
            linked,
            linking,
            model.withOwnModule(),
            model.excluded(),
            excludedByUs,
            managed,
            recent,
            refused,
            linkedThisRun,
            stalledThisRun,
            this.trustAsked.get(),
            unlinkFailed,
            withData,
            unexcluded
         );
         Java2026Jackson.Action jackson = Java2026Jackson.action(
            key, enabled, model.jackson().state(), model.jackson().dependency(), this.jacksonDownload.get() == Java2026Workspace.JacksonDownload.IDLE
         );
         this.apply(project, opening, names, gradle, model, snapshot, Java2026WorkspacePlan.plan(snapshot), jackson);
      } else {
         if (opening != null && !project.isDisposed()) {
            this.log.log(Level.INFO, "Java 2026: " + opening.key() + " is open outside the course project, its folder is left as is");
         }
      }
   }

   private void apply(
      Project project,
      Java2026Workspace.Opening opening,
      List<String> names,
      GradleProjects gradle,
      Java2026Workspace.CourseModel model,
      Java2026WorkspacePlan.Snapshot snapshot,
      Java2026WorkspacePlan.Plan planned,
      Java2026Jackson.Action jackson
   ) {
      if (planned.layWrapper()) {
         this.layWrapper(opening.key(), opening.folder());
      }

      if (model.module() == null) {
         if (opening != null) {
            this.log.log(Level.INFO, "Java 2026: no module " + courseModuleName() + " in the course project, Gradle folders are left as is");
         }
      } else {
         if (jackson == Java2026Jackson.Action.DOWNLOAD) {
            this.downloadJackson(project);
         }

         Set<String> failed = new TreeSet<>();

         for (String folder : planned.unlink()) {
            if (project.isDisposed()) {
               return;
            }

            if (!gradle.unlink(project, folder)) {
               failed.add(folder);
            } else {
               this.log
                  .log(
                     Level.INFO,
                     "Java 2026: "
                        + folder
                        + (
                           planned.relink() && folder.equals(snapshot.currentFolder())
                              ? " unlinked to be linked again: it is linked, but has no Gradle module or project data"
                              : " unlinked: more than 3 Gradle tasks are kept linked"
                        )
                  );
            }
         }

         Java2026WorkspacePlan.Plan plan = failed.isEmpty() ? planned : Java2026WorkspacePlan.afterUnlink(snapshot, failed);
         if (!failed.isEmpty()) {
            this.log
               .log(Level.INFO, "Java 2026: " + failed + " stay linked: unlinking failed, they are neither excluded nor unlinked again until the IDE restarts");
         }

         boolean addJackson = jackson == Java2026Jackson.Action.ADD_DEPENDENCY;
         if (plan.writesModel() || addJackson) {
            if (project.isDisposed() || model.module().isDisposed()) {
               return;
            }

            if (plan.excludedByUsWhileWriting() != null) {
               PropertiesComponent.getInstance(project).setList("com.homework.plugin.java2026.gradleExcluded", plan.excludedByUsWhileWriting());
            }

            AtomicBoolean restored = new AtomicBoolean();
            ModuleRootModificationUtil.updateModel(model.module(), root -> {
               exclusions(root, plan.exclude(), plan.unexclude());
               restored.set(addJackson && Java2026JacksonLibrary.depend(root, project));
            });
            if (plan.writesModel()) {
               unexcludedThisRun(project).addAll(plan.unexclude());
               this.log.log(Level.INFO, "Java 2026: excluded " + plan.exclude() + ", no longer excluded " + plan.unexclude());
            }

            if (restored.get()) {
               this.log.log(Level.INFO, "Java 2026: the dependency of the course module on jackson-3 restored");
            }
         }

         if (plan.excludedByUs() != null) {
            if (project.isDisposed()) {
               return;
            }

            PropertiesComponent.getInstance(project).setList("com.homework.plugin.java2026.gradleExcluded", plan.excludedByUs());
         }

         if (plan.recent() != null) {
            if (project.isDisposed()) {
               return;
            }

            PropertiesComponent.getInstance(project).setList("com.homework.plugin.java2026.gradleRecent", plan.recent());
         }

         if (plan.link() || plan.relink()) {
            if (project.isDisposed()) {
               return;
            }

            this.link(project, opening, names, gradle, plan.relink());
         }

         if (plan.askTrust()) {
            this.askTrust(project, opening);
         }

         if (plan.settleLater()) {
            this.settleLater(project, opening);
         }
      }
   }

   private static void exclusions(ModifiableRootModel root, Set<String> exclude, Set<String> unexclude) {
      for (ContentEntry entry : root.getContentEntries()) {
         Map<String, String> present = new HashMap<>();

         for (String url : entry.getExcludeFolderUrls()) {
            present.put(VfsUtilCore.urlToPath(url), url);
         }

         GradleExclusions.Edits edits = GradleExclusions.edits(VfsUtilCore.urlToPath(entry.getUrl()), present.keySet(), exclude, unexclude);

         for (String folder : edits.add()) {
            entry.addExcludeFolder(VfsUtilCore.pathToUrl(folder));
         }

         for (String folder : edits.remove()) {
            entry.removeExcludeFolder(present.get(folder));
         }
      }
   }

   private void link(Project project, Java2026Workspace.Opening opening, List<String> names, GradleProjects gradle, boolean relink) {
      String scriptName = Java2026Gradle.scriptToLink(names);
      VirtualFile script = scriptName == null ? null : VirtualFileManager.getInstance().refreshAndFindFileByNioPath(opening.folder().resolve(scriptName));
      if (script != null && script.getParent() != null) {
         String folder = script.getParent().getPath();
         if (gradle.link(project, script, false)) {
            this.log.log(Level.INFO, "Java 2026: " + (relink ? "linking again " : "linking ") + folder);
            PluginNotifications.expire("gradle.trust");
            this.showSyncBalloon(project, opening.task(), folder);
         }
      } else {
         this.log.log(Level.INFO, "Java 2026: no Gradle script of " + opening.key() + " in the IDE, it is not linked");
      }
   }

   private void showSyncBalloon(Project project, Task task, String folder) {
      LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      String title = task.getTitle() != null ? task.getTitle() : task.getKey();
      PluginNotifications.offerOnce(
         "gradle.sync:" + folder,
         texts.getString("gradle.sync.title"),
         String.format(texts.getString("gradle.sync"), HtmlSafeText.escape(title)),
         texts.getString("build.window.open"),
         () -> openBuildWindow(project)
      );
      this.watchSyncBalloon(project, folder);
   }

   private void watchSyncBalloon(Project project, String folder) {
      AppExecutorUtil.getAppScheduledExecutorService().schedule(() -> this.enqueue("the sync balloon of " + folder + " was not checked", () -> {
         GradleProjects gradle = GradleProjects.get();
         if (!project.isDisposed() && gradle != null && gradle.isLinking(project, folder)) {
            this.watchSyncBalloon(project, folder);
         } else {
            PluginNotifications.expire("gradle.sync:" + folder);
            if (!project.isDisposed() && gradle != null && gradle.isLinkLapsed(project, folder)) {
               this.log.log(Level.INFO, "Java 2026: linking " + folder + " did not start or finish in time, reconciling");
               this.reconcile(project);
            }
         }
      }), GradleLinkMarks.UNCONFIRMED_MILLIS, TimeUnit.MILLISECONDS);
   }

   private static void openBuildWindow(Project project) {
      if (!project.isDisposed()) {
         BuildContentManager.getInstance(project).getOrCreateToolWindow().show();
      }
   }

   private void askTrust(Project project, Java2026Workspace.Opening opening) {
      this.trustAsked.set(true);
      LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginNotifications.offerOnce(
         "gradle.trust",
         texts.getString("gradle.trust.title"),
         texts.getString("gradle.trust"),
         texts.getString("gradle.trust.action"),
         () -> this.trustAndRetry(project, opening)
      );
      this.log.log(Level.INFO, "Java 2026: the course project is not trusted, Gradle tasks are not linked; the student is asked");
   }

   private void trustAndRetry(Project project, Java2026Workspace.Opening opening) {
      if (!project.isDisposed() && ProjectTrust.trust(project)) {
         this.log.log(Level.INFO, "Java 2026: the student trusted the course project");
         if (project.getUserData(LAST_OPENED) == opening) {
            this.taskOpened(project, opening.task(), opening.folder());
         } else {
            this.reconcile(project);
         }
      }
   }

   private void settleLater(Project project, Java2026Workspace.Opening opening) {
      if (opening != null && opening.recheckScheduled().compareAndSet(false, true)) {
         AppExecutorUtil.getAppScheduledExecutorService()
            .schedule(
               () -> this.enqueue("the folder of " + opening.key() + " was not prepared", () -> this.prepare(project, opening)), 5000L, TimeUnit.MILLISECONDS
            );
      }
   }

   private boolean rememberRefusal(Project project, String folderPath, boolean refuse) {
      PluginProjectService projects = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
      if (!project.isDisposed() && projects != null && projects.isCurrentProjectEqualToNeeded(project)) {
         String folder = Java2026Gradle.pathFromSrc(vfsPath(projects.getSourceFilesPath()), folderPath);
         PropertiesComponent properties = PropertiesComponent.getInstance(project);
         List<String> before = orEmpty(properties.getList("com.homework.plugin.java2026.gradleRefused"));
         List<String> after = Java2026WorkspacePlan.refusals(before, folder, refuse);
         if (after.equals(before)) {
            return false;
         }

         properties.setList("com.homework.plugin.java2026.gradleRefused", after);
         return true;
      } else {
         return false;
      }
   }

   private void putFirst(Project project, String folderPath) {
      PluginProjectService projects = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
      if (!project.isDisposed() && projects != null && projects.isCurrentProjectEqualToNeeded(project)) {
         String folder = Java2026Gradle.pathFromSrc(vfsPath(projects.getSourceFilesPath()), folderPath);
         PropertiesComponent properties = PropertiesComponent.getInstance(project);
         List<String> before = orEmpty(properties.getList("com.homework.plugin.java2026.gradleRecent"));
         List<String> after = GradleRecency.linkedByStudent(before, folder);
         if (!after.equals(before)) {
            properties.setList("com.homework.plugin.java2026.gradleRecent", after);
         }
      }
   }

   private static Java2026Workspace.CourseModel courseModel(Project project) {
      String name = courseModuleName();
      return (Java2026Workspace.CourseModel)ApplicationManager.getApplication().runReadAction(() -> {
         if (project.isDisposed()) {
            return Java2026Workspace.CourseModel.NONE;
         }

         ModuleManager modules = ModuleManager.getInstance(project);
         Module course = modules.findModuleByName(name);
         if (course == null) {
            return Java2026Workspace.CourseModel.NONE;
         }

         Set<String> excluded = new TreeSet<>();

         for (ContentEntry entry : ModuleRootManager.getInstance(course).getContentEntries()) {
            for (String url : entry.getExcludeFolderUrls()) {
               excluded.add(VfsUtilCore.urlToPath(url));
            }
         }

         Set<String> withOwnModule = new TreeSet<>();

         for (Module module : modules.getModules()) {
            if (module != course) {
               for (String url : ModuleRootManager.getInstance(module).getContentRootUrls()) {
                  withOwnModule.add(VfsUtilCore.urlToPath(url));
               }
            }
         }

         return new Java2026Workspace.CourseModel(course, withOwnModule, excluded, Java2026JacksonLibrary.facts(project, course));
      });
   }

   private void warnIfIdeTooOld(String key) {
      if (Java2026Gradle.needsNewerIde(key, ApplicationInfo.getInstance().getBuild().getBaselineVersion()) && IDE_WARNED.compareAndSet(false, true)) {
         LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         PluginNotifications.warnOnce("ide.java2026.too.old", texts.getString("ide.java2026.too.old.title"), texts.getString("ide.java2026.too.old"));
         this.log.log(Level.INFO, "Java 2026: " + ApplicationInfo.getInstance().getBuild() + " is older than 261, the student is told to update the IDE");
      }
   }

   private void downloadJackson(Project project) {
      if (this.jacksonDownload.compareAndSet(Java2026Workspace.JacksonDownload.IDLE, Java2026Workspace.JacksonDownload.RUNNING)) {
         this.log.log(Level.INFO, "Java 2026: downloading tools.jackson.core:jackson-databind:3.1.8 for the course module");

         try {
            this.startJacksonDownload(project);
         } catch (Exception e) {
            this.jacksonDownload.set(Java2026Workspace.JacksonDownload.FAILED);
            Failures.logUnlessCancelled(this.log, "Java 2026: tools.jackson.core:jackson-databind:3.1.8 was not downloaded", e);
         }
      }
   }

   private void startJacksonDownload(Project project) {
      Java2026JacksonLibrary.download(project, classes -> {
         try {
            if (classes.isEmpty()) {
               this.jacksonFailed("nothing was resolved");
            } else {
               this.enqueue("jackson-3 was not attached", () -> this.attachJackson(project, classes));
            }
         } catch (Exception e) {
            this.jacksonDownload.set(Java2026Workspace.JacksonDownload.FAILED);
            Failures.logUnlessCancelled(this.log, "Java 2026: jackson-3 was not attached", e);
         }
      }, error -> this.jacksonFailed(String.valueOf(error)));
   }

   private void jacksonFailed(String reason) {
      this.jacksonDownload.set(Java2026Workspace.JacksonDownload.FAILED);
      this.log
         .log(
            Level.INFO,
            "Java 2026: tools.jackson.core:jackson-databind:3.1.8 was not downloaded ("
               + reason
               + "), the course module stays without it until the IDE restarts"
         );
   }

   private void attachJackson(Project project, List<VirtualFile> classes) {
      try {
         PluginProjectService projects = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
         if (project.isDisposed() || projects == null || !projects.isCurrentProjectEqualToNeeded(project)) {
            return;
         }

         AtomicBoolean ours = new AtomicBoolean();
         ApplicationManager.getApplication().invokeAndWait(() -> {
            if (!project.isDisposed()) {
               ApplicationManager.getApplication().runWriteAction(() -> ours.set(Java2026JacksonLibrary.write(project, classes)));
            }
         });
         if (!ours.get()) {
            this.log.log(Level.INFO, "Java 2026: the project library jackson-3 is not ours or the project is closed, the course module is left as is");
            return;
         }

         Module course = courseModel(project).module();
         if (course != null && !course.isDisposed()) {
            AtomicBoolean added = new AtomicBoolean();
            ModuleRootModificationUtil.modifyModel(course, root -> {
               added.set(Java2026JacksonLibrary.depend(root, project));
               return added.get();
            });
            this.log
               .log(
                  Level.INFO,
                  "Java 2026: tools.jackson.core:jackson-databind:3.1.8 attached as jackson-3"
                     + (
                        added.get()
                           ? ", the course module depends on it"
                           : ", no new dependency: the course module has it already or the library roots are not on disk"
                     )
               );
            return;
         }
      } finally {
         this.jacksonDownload.set(Java2026Workspace.JacksonDownload.IDLE);
      }
   }

   private static String courseModuleName() {
      return ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("project.name");
   }

   private void logSwitchOnce() {
      if (this.switchLogged.compareAndSet(false, true)) {
         String raw = System.getProperty("javarush.plugin.java2026-gradle");
         this.log
            .log(
               Level.INFO,
               "Java 2026: -Djavarush.plugin.java2026-gradle=" + raw + ", Gradle tasks are linked automatically: " + Java2026Gradle.autoLinkEnabled(raw)
            );
      }
   }

   private static Set<String> unexcludedThisRun(Project project) {
      Set<String> unexcluded = (Set<String>)project.getUserData(UNEXCLUDED_THIS_RUN);
      if (unexcluded != null) {
         return unexcluded;
      }

      synchronized (UNEXCLUDED_THIS_RUN) {
         unexcluded = (Set<String>)project.getUserData(UNEXCLUDED_THIS_RUN);
         if (unexcluded == null) {
            unexcluded = ConcurrentHashMap.newKeySet();
            project.putUserData(UNEXCLUDED_THIS_RUN, unexcluded);
         }

         return unexcluded;
      }
   }

   private static PropertiesPersistenceService settings() {
      return (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
   }

   private static String vfsPath(Path path) {
      VirtualFile file = VirtualFileManager.getInstance().refreshAndFindFileByNioPath(path);
      return file != null ? file.getPath() : path.toString().replace('\\', '/');
   }

   private static Set<String> under(String srcPath, Set<String> fromSrc) {
      Set<String> absolute = new TreeSet<>();
      String root = srcPath.endsWith("/") ? srcPath : srcPath + "/";

      for (String folder : fromSrc) {
         absolute.add(root + folder);
      }

      return absolute;
   }

   private static List<String> orEmpty(List<String> list) {
      return list == null ? List.of() : list;
   }

   private List<String> namesIn(String key, Path folder) {
      try (Stream<Path> children = Files.list(folder)) {
         return children.map(child -> String.valueOf(child.getFileName())).toList();
      } catch (IOException e) {
         this.log.log(Level.INFO, "Java 2026: the folder of " + key + " is not readable: " + e);
         return List.of();
      }
   }

   private void layWrapper(String key, Path folder) {
      GradleWrapperUnpacker.Result result;
      try {
         label63: {
            try (InputStream archive = Java2026Workspace.class.getResourceAsStream("/gradle/java2026-wrapper.zip")) {
               if (archive != null) {
                  result = GradleWrapperUnpacker.lay(folder, archive);
                  break label63;
               }

               this.log.log(Level.INFO, "Java 2026: no /gradle/java2026-wrapper.zip in the plugin, Gradle wrapper not laid");
            }

            return;
         }
      } catch (IOException e) {
         this.log.log(Level.INFO, "Java 2026: Gradle wrapper not laid into " + key + ": " + e);
         return;
      }

      if (!result.written().isEmpty()) {
         this.log.log(Level.INFO, "Java 2026: Gradle wrapper 9.8.1 laid into " + key + ": " + result.written());
         refresh(folder);
      }

      if (!result.missing().isEmpty() || !result.problems().isEmpty()) {
         this.log.log(Level.INFO, "Java 2026: Gradle wrapper in " + key + " is incomplete, missing " + result.missing() + " " + result.problems());
      }
   }

   private static void refresh(Path folder) {
      VirtualFile dir = VirtualFileManager.getInstance().refreshAndFindFileByNioPath(folder);
      if (dir != null) {
         VfsUtil.markDirtyAndRefresh(false, true, true, new VirtualFile[]{dir});
      }
   }

   record CourseModel(Module module, Set<String> withOwnModule, Set<String> excluded, Java2026JacksonLibrary.Facts jackson) {
      static final Java2026Workspace.CourseModel NONE = new Java2026Workspace.CourseModel(null, Set.of(), Set.of(), Java2026JacksonLibrary.Facts.NONE);
   }

   enum JacksonDownload {
      IDLE,
      RUNNING,
      FAILED;
   }

   record Opening(Task task, String key, Path folder, long openedAtNanos, AtomicBoolean recheckScheduled) {
      long currentForMillis() {
         return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - this.openedAtNanos);
      }
   }
}
