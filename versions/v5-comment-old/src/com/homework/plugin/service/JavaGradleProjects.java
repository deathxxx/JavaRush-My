package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.GradleDataLoaded;
import com.homework.plugin.service.lang.GradleLinkMarks;
import com.homework.plugin.service.lang.GradleProjects;
import com.homework.plugin.service.lang.GradleUnlinkFailures;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PlatformCollections;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.ProjectKeys;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionUiKind;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.ex.ActionUtil;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;
import com.intellij.openapi.application.Application;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.externalSystem.model.ExternalProjectInfo;
import com.intellij.openapi.externalSystem.model.ProjectSystemId;
import com.intellij.openapi.externalSystem.service.project.ProjectDataManager;
import com.intellij.openapi.externalSystem.service.project.manage.ExternalProjectsManager;
import com.intellij.openapi.externalSystem.service.project.manage.ExternalProjectsManagerImpl;
import com.intellij.openapi.externalSystem.settings.AbstractExternalSystemLocalSettings;
import com.intellij.openapi.externalSystem.settings.AbstractExternalSystemSettings;
import com.intellij.openapi.externalSystem.settings.ExternalProjectSettings;
import com.intellij.openapi.externalSystem.util.ExternalSystemApiUtil;
import com.intellij.openapi.module.ModifiableModuleModel;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.vfs.VirtualFile;
import java.util.Collections;
import java.util.ConcurrentModificationException;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class JavaGradleProjects implements GradleProjects {
   private static final ProjectSystemId GRADLE = new ProjectSystemId("GRADLE");
   private static final Key<GradleLinkMarks> MARKS = ProjectKeys.create("com.homework.plugin.gradle.linkMarks");
   private static final int READ_ATTEMPTS = 3;
   private final Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private static final Key<Set<String>> OUR_UNLINKS = ProjectKeys.create("com.homework.plugin.gradle.ourUnlinks");
   private static final Key<GradleDataLoaded> DATA_LOADED = ProjectKeys.create("com.homework.plugin.gradle.projectDataLoaded");
   private static final Key<GradleUnlinkFailures> UNLINK_FAILED = ProjectKeys.create("com.homework.plugin.gradle.unlinkFailed");

   @Override
   public boolean isLinked(Project project, String folderPath) {
      return folderPath != null && usable(project) ? Boolean.TRUE.equals(onEdt(() -> this.linkedNow(project, folderPath))) : false;
   }

   @Override
   public Set<String> linkedFolders(Project project) {
      if (!usable(project)) {
         return Set.of();
      }

      Set<String> folders = onEdt(() -> this.linkedFoldersNow(project));
      return folders == null ? Set.of() : folders;
   }

   @Override
   public boolean isLinking(Project project, String folderPath) {
      return project != null && marks(project).busy(folderPath);
   }

   @Override
   public Set<String> linkingFolders(Project project) {
      return project == null ? Set.of() : marks(project).busy();
   }

   @Override
   public boolean link(Project project, VirtualFile gradleScript, boolean studentAsked) {
      if (usable(project) && gradleScript != null && gradleScript.getParent() != null) {
         String folder = gradleScript.getParent().getPath();
         if (ActionManager.getInstance().getAction("Gradle.ImportExternalProject") == null) {
            this.log.info("Gradle: no action Gradle.ImportExternalProject, " + folder + " is not linked");
            return false;
         }

         if (this.isLinked(project, folder)) {
            return false;
         }

         GradleLinkMarks marks = marks(project);
         if (studentAsked) {
            markByStudent(project, folder, marks);
         } else if (!marks.tryMark(folder)) {
            return false;
         }

         ApplicationManager.getApplication()
            .invokeLater(() -> this.runLinkAction(project, gradleScript, folder), ModalityState.nonModal(), PluginUnload.EXPIRED);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void linkEnded(Project project, String folderPath) {
      if (project != null) {
         marks(project).syncEnded(folderPath);
      }
   }

   @Override
   public boolean unlink(Project project, String folderPath) {
      return folderPath != null && usable(project) ? Boolean.TRUE.equals(onEdt(() -> this.unlinkNow(project, folderPath))) : false;
   }

   private void runLinkAction(Project project, VirtualFile gradleScript, String folder) {
      if (!project.isDisposed() && gradleScript.isValid()) {
         try {
            if (this.linkedNow(project, folder)) {
               marks(project).clearUnconfirmed(folder);
               return;
            }

            AnAction action = ActionManager.getInstance().getAction("Gradle.ImportExternalProject");
            if (action == null) {
               marks(project).clearUnconfirmed(folder);
               this.log.info("Gradle: action Gradle.ImportExternalProject is gone, " + folder + " is not linked");
               return;
            }

            marks(project).restartUnconfirmed(folder);
            DataContext context = SimpleDataContext.builder().add(CommonDataKeys.PROJECT, project).add(CommonDataKeys.VIRTUAL_FILE, gradleScript).build();
            AnActionEvent event = AnActionEvent.createEvent(context, null, "unknown", ActionUiKind.POPUP, null);
            ApplicationManager.getApplication().runWriteIntentReadAction(() -> {
               ActionUtil.performActionDumbAwareWithCallbacks(action, event);
               return null;
            });
            this.log.info("Gradle: linking " + folder);
         } catch (Exception e) {
            marks(project).clearUnconfirmed(folder);
            Failures.logUnlessCancelled(this.log, "Gradle: cannot link " + folder, e);
         }
      } else {
         marks(project).clearUnconfirmed(folder);
      }
   }

   private boolean unlinkNow(Project project, String folder) {
      if (project.isDisposed()) {
         return false;
      }

      Set<String> ours = ourUnlinks(project);
      ours.add(folder);

      try {
         AbstractExternalSystemLocalSettings<?> local = ExternalSystemApiUtil.getLocalSettings(project, GRADLE);
         local.forgetExternalProjects(PlatformCollections.setOf(folder));
         boolean wasLinked = ExternalSystemApiUtil.getSettings(project, GRADLE).unlinkExternalProject(folder);
         ExternalProjectsManagerImpl.getInstance(project).forgetExternalProjectData(GRADLE, folder);
         int[] disposed = new int[]{0};
         WriteAction.run(() -> disposed[0] = disposeModulesOf(project, folder));
         this.log.info("Gradle: unlinked " + folder + " (was linked: " + wasLinked + ", modules removed: " + disposed[0] + ")");
         unlinkFailures(project).unlinked(folder);
         return true;
      } catch (Exception e) {
         if (e instanceof ProcessCanceledException cancelled) {
            throw cancelled;
         } else {
            if (unlinkFailures(project).failed(folder)) {
               Failures.logUnlessCancelled(this.log, "Gradle: cannot unlink " + folder, e);
            } else {
               this.log.log(Level.INFO, "Gradle: cannot unlink " + folder + " again: " + e);
            }

            return false;
         }
      } finally {
         ours.remove(folder);
         marks(project).clear(folder);
      }
   }

   private static int disposeModulesOf(Project project, String folder) {
      ModuleManager manager = ModuleManager.getInstance(project);
      ModifiableModuleModel model = manager.getModifiableModel();
      int disposed = 0;

      for (Module module : manager.getModules()) {
         if (ExternalSystemApiUtil.isExternalSystemAwareModule(GRADLE, module) && folder.equals(ExternalSystemApiUtil.getExternalRootProjectPath(module))) {
            model.disposeModule(module);
            disposed++;
         }
      }

      if (disposed > 0) {
         model.commit();
      } else {
         model.dispose();
      }

      return disposed;
   }

   private boolean linkedNow(Project project, String folder) {
      if (project.isDisposed()) {
         return false;
      }

      AbstractExternalSystemSettings<?, ?, ?> settings = ExternalSystemApiUtil.getSettings(project, GRADLE);
      Boolean linked = this.readSettings(() -> settings.getLinkedProjectSettings(folder) != null);
      return Boolean.TRUE.equals(linked);
   }

   private Set<String> linkedFoldersNow(Project project) {
      if (project.isDisposed()) {
         return Set.of();
      }

      AbstractExternalSystemSettings<?, ?, ?> settings = ExternalSystemApiUtil.getSettings(project, GRADLE);
      Set<String> folders = this.readSettings(() -> {
         Set<String> paths = new TreeSet<>();

         for (ExternalProjectSettings linked : settings.getLinkedProjectsSettings()) {
            if (linked.getExternalProjectPath() != null) {
               paths.add(linked.getExternalProjectPath());
            }
         }

         return paths;
      });
      return folders == null ? Set.of() : Collections.unmodifiableSet(folders);
   }

   private <T> T readSettings(Supplier<T> read) {
      for (int attempt = 1; attempt <= 3; attempt++) {
         try {
            return read.get();
         } catch (ConcurrentModificationException e) {
            this.log.log(Level.INFO, "Gradle: linked projects changed while reading, attempt " + attempt, e);
         }
      }

      return null;
   }

   private static boolean usable(Project project) {
      return project != null && !project.isDisposed() && ExternalSystemApiUtil.getManager(GRADLE) != null;
   }

   private static GradleLinkMarks marks(Project project) {
      GradleLinkMarks marks = (GradleLinkMarks)project.getUserData(MARKS);
      if (marks != null) {
         return marks;
      }

      synchronized (MARKS) {
         marks = (GradleLinkMarks)project.getUserData(MARKS);
         if (marks == null) {
            marks = new GradleLinkMarks();
            project.putUserData(MARKS, marks);
         }

         return marks;
      }
   }

   private static <T> T onEdt(Supplier<T> work) {
      Application application = ApplicationManager.getApplication();
      if (application.isDispatchThread()) {
         return work.get();
      }

      AtomicReference<T> result = new AtomicReference<>();
      application.invokeAndWait(() -> result.set(work.get()), ModalityState.nonModal());
      return result.get();
   }

   @Override
   public long linkingAgeMillis(Project project, String folderPath) {
      return project == null ? -1L : marks(project).ageMillis(folderPath);
   }

   @Override
   public void linkStarted(Project project, String folderPath) {
      if (project != null) {
         marks(project).confirm(folderPath);
      }
   }

   @Override
   public Set<String> linkedThisRun(Project project) {
      return project == null ? Set.of() : marks(project).startedThisRun();
   }

   @Override
   public void linkFailed(Project project, String folderPath) {
      if (project != null) {
         marks(project).syncFailed(folderPath);
      }
   }

   @Override
   public void importEnded(Project project, String folderPath) {
      if (project != null) {
         marks(project).importEnded(folderPath);
      }
   }

   @Override
   public boolean isLinkLapsed(Project project, String folderPath) {
      return project != null && marks(project).lapsed(folderPath);
   }

   @Override
   public Set<String> stalledThisRun(Project project) {
      return project == null ? Set.of() : marks(project).stalledThisRun();
   }

   static boolean linkingNow(Project project, String folderPath) {
      return project != null && folderPath != null && marks(project).busy(folderPath);
   }

   static boolean unlinkingNow(Project project, String folderPath) {
      Set<String> ours = project == null ? null : (Set)project.getUserData(OUR_UNLINKS);
      return ours != null && folderPath != null && ours.contains(folderPath);
   }

   private static Set<String> ourUnlinks(Project project) {
      Set<String> ours = (Set<String>)project.getUserData(OUR_UNLINKS);
      if (ours != null) {
         return ours;
      }

      synchronized (OUR_UNLINKS) {
         ours = (Set<String>)project.getUserData(OUR_UNLINKS);
         if (ours == null) {
            ours = ConcurrentHashMap.newKeySet();
            project.putUserData(OUR_UNLINKS, ours);
         }

         return ours;
      }
   }

   private static void markByStudent(Project project, String folder, GradleLinkMarks marks) {
      marks.mark(folder);
      Java2026Workspace workspace = (Java2026Workspace)ApplicationManager.getApplication().getService(Java2026Workspace.class);
      if (workspace != null) {
         workspace.studentLinks(project, folder);
      }
   }

   @Override
   public Set<String> withProjectData(Project project) {
      if (usable(project) && projectDataLoaded(project)) {
         Set<String> folders = new TreeSet<>();

         for (ExternalProjectInfo info : ProjectDataManager.getInstance().getExternalProjectsData(project, GRADLE)) {
            if (info.getExternalProjectStructure() != null && info.getExternalProjectPath() != null) {
               folders.add(info.getExternalProjectPath().replace('\\', '/'));
            }
         }

         return Collections.unmodifiableSet(folders);
      } else {
         return null;
      }
   }

   private static boolean projectDataLoaded(Project project) {
      return dataLoaded(project).loaded(done -> ExternalProjectsManager.getInstance(project).runWhenInitialized(done), () -> {
         Java2026Workspace workspace = (Java2026Workspace)ApplicationManager.getApplication().getService(Java2026Workspace.class);
         if (workspace != null && !project.isDisposed()) {
            workspace.reconcile(project);
         }
      });
   }

   private static GradleDataLoaded dataLoaded(Project project) {
      GradleDataLoaded loaded = (GradleDataLoaded)project.getUserData(DATA_LOADED);
      if (loaded != null) {
         return loaded;
      }

      synchronized (DATA_LOADED) {
         loaded = (GradleDataLoaded)project.getUserData(DATA_LOADED);
         if (loaded == null) {
            loaded = new GradleDataLoaded();
            project.putUserData(DATA_LOADED, loaded);
         }

         return loaded;
      }
   }

   @Override
   public Set<String> unlinkFailedThisRun(Project project) {
      return project == null ? Set.of() : unlinkFailures(project).thisRun();
   }

   private static GradleUnlinkFailures unlinkFailures(Project project) {
      GradleUnlinkFailures failed = (GradleUnlinkFailures)project.getUserData(UNLINK_FAILED);
      if (failed != null) {
         return failed;
      }

      synchronized (UNLINK_FAILED) {
         failed = (GradleUnlinkFailures)project.getUserData(UNLINK_FAILED);
         if (failed == null) {
            failed = new GradleUnlinkFailures();
            project.putUserData(UNLINK_FAILED, failed);
         }

         return failed;
      }
   }
}
