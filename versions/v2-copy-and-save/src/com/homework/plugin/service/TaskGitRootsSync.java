package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.OneInQueue;
import com.homework.plugin.util.OwnedTimer;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.WriteIntent;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.SystemInfo;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vcs.VcsDirectoryMapping;
import com.intellij.util.concurrency.AppExecutorUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class TaskGitRootsSync {
   private static final ExecutorService QUEUE = AppExecutorUtil.createBoundedApplicationPoolExecutor("JavaRush task Git roots", 1);
   static final int WATCH_SECONDS = 5;
   private static final OwnedTimer<Project> WATCH = new OwnedTimer<>(
      tick -> AppExecutorUtil.getAppScheduledExecutorService().scheduleWithFixedDelay(tick, 5L, 5L, TimeUnit.SECONDS), TaskGitRootsSync::queueTick
   );
   private static final OneInQueue TICK = new OneInQueue();

   private TaskGitRootsSync() {
   }

   public static void projectOpened(Project project, Logger log) {
      request(project, TaskGitRoots.Occasion.PROJECT_OPENED, List.of(), log);
   }

   public static void taskOnDisk(Project project, String taskKey, Logger log) {
      String folder = TaskGitRoots.folderOfKey(taskKey);
      request(project, TaskGitRoots.Occasion.TASK_ON_DISK, folder == null ? List.of() : List.of(folder), log);
   }

   static void filesChanged(Project project, Collection<String> folders, Logger log) {
      request(project, TaskGitRoots.Occasion.FILES_CHANGED, folders, log);
   }

   static String srcOf(Project project) {
      String root = project.isDisposed() ? null : CourseVcsSettings.courseRootOf(project.getBasePath());
      return root == null ? null : root + "/src";
   }

   private static void request(Project project, TaskGitRoots.Occasion occasion, Collection<String> folders, Logger log) {
      if (project != null && !project.isDisposed()) {
         try {
            QUEUE.execute(() -> {
               try {
                  collect(project, occasion, folders, log);
               } catch (RuntimeException | LinkageError e) {
                  notSynced(log, e);
               }
            });
         } catch (RuntimeException e) {
            notSynced(log, e);
         }
      }
   }

   private static void collect(Project project, TaskGitRoots.Occasion occasion, Collection<String> folders, Logger log) {
      PluginProjectService projects = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
      if (!project.isDisposed() && projects != null && projects.isCurrentProjectEqualToNeeded(project)) {
         String src = srcOf(project);
         if (src != null) {
            List<String> ours = orEmpty(PropertiesComponent.getInstance(project).getList("com.homework.plugin.taskGitRoots"));
            List<TaskGitRoots.Folder> checked = TaskGitRoots.foldersOnThisMachine(src, occasion, ours, folders, () -> settings().getCurrentTaskKey());
            rewatch(project, src, checked, log);
            if (TaskGitRoots.worthApplying(ours, checked)) {
               ApplicationManager.getApplication()
                  .invokeLater(() -> WriteIntent.run(() -> apply(project, src, occasion, checked, log)), PluginUnload.or(project.getDisposed()));
            }
         }
      }
   }

   private static void apply(Project project, String src, TaskGitRoots.Occasion occasion, List<TaskGitRoots.Folder> checked, Logger log) {
      if (!project.isDisposed()) {
         try {
            ProjectLevelVcsManager vcs = ProjectLevelVcsManager.getInstance(project);
            PropertiesComponent memory = PropertiesComponent.getInstance(project);
            TaskGitRoots.Plan<VcsDirectoryMapping> plan = TaskGitRoots.plan(
               src,
               occasion,
               vcs.getDirectoryMappings(),
               VcsDirectoryMapping::getDirectory,
               VcsDirectoryMapping::getVcs,
               orEmpty(memory.getList("com.homework.plugin.taskGitRoots")),
               checked,
               vcs.findVcsByName("Git") != null,
               !SystemInfo.isFileSystemCaseSensitive
            );
            if (plan.mappingsChanged()) {
               List<VcsDirectoryMapping> next = new ArrayList<>(plan.kept());

               for (String folder : plan.added()) {
                  next.add(new VcsDirectoryMapping(folder, "Git"));
               }

               vcs.setDirectoryMappings(next);
               log.log(
                  Level.INFO,
                  "Task Git roots ("
                     + occasion.reason()
                     + "): added "
                     + plan.added()
                     + ", removed "
                     + plan.removed().stream().map(VcsDirectoryMapping::getDirectory).toList()
               );
            }

            if (plan.oursChanged()) {
               memory.setList("com.homework.plugin.taskGitRoots", plan.ours());
            }
         } catch (RuntimeException e) {
            Failures.logUnlessCancelled(log, "Task Git roots not written (" + occasion.reason() + ")", e);
         }
      }
   }

   public static void windowActivated() {
      if (WATCH.owner() != null) {
         queueTick();
      }
   }

   private static void rewatch(Project project, String src, List<TaskGitRoots.Folder> checked, Logger log) {
      String key = settings().getCurrentTaskKey();
      follow(project, key, TaskGitRoots.watchOnThisMachine(src, key, checked, !SystemInfo.isFileSystemCaseSensitive), log);
   }

   private static void follow(Project project, String key, TaskGitRoots.Watch next, Logger log) {
      if (!next.keepsWatching()) {
         WATCH.stop();
      } else if (WATCH.start(project)) {
         log.log(Level.INFO, "Task Git roots: watching the folder of " + key + " for .git every 5 s");
      }

      if (next.syncs()) {
         request(project, TaskGitRoots.Occasion.CURRENT_TASK, List.of(TaskGitRoots.folderOfKey(key)), log);
      }
   }

   private static void queueTick() {
      TICK.offer(QUEUE, () -> {
         try {
            tick();
         } catch (RuntimeException | LinkageError e) {
            notSynced(logger(), e);
         }
      });
   }

   private static void tick() {
      Project project = WATCH.owner();
      if (project != null) {
         PluginProjectService projects = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
         String src = !project.isDisposed() && projects != null && projects.isCurrentProjectEqualToNeeded(project) ? srcOf(project) : null;
         if (src == null) {
            WATCH.stop();
         } else {
            String key = settings().getCurrentTaskKey();
            follow(project, key, TaskGitRoots.watchOnThisMachine(src, key, List.of(), !SystemInfo.isFileSystemCaseSensitive), logger());
         }
      }
   }

   static void notSynced(Logger log, Throwable failure) {
      if (failure instanceof ProcessCanceledException cancelled) {
         throw cancelled;
      } else {
         log.log(Level.WARNING, "Task Git roots not synchronized: " + failure, failure);
      }
   }

   static Logger logger() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }

   private static PropertiesPersistenceService settings() {
      return (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
   }

   private static List<String> orEmpty(List<String> list) {
      return list == null ? List.of() : list;
   }
}
