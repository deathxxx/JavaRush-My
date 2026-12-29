package com.homework.plugin.service.synchronizer;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.client.dto.TaskStatusUpdateInfo;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.task.CourseSkeletonLoader;
import com.homework.plugin.task.CourseStatusIndex;
import com.homework.plugin.task.LazyTreeMode;
import com.homework.plugin.task.StatusArrival;
import com.homework.plugin.task.StatusRefresh;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.task.TaskTrees;
import com.homework.plugin.task.TreeNodeVisibility;
import com.homework.plugin.task.UncoveredQuests;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.visualtree.MyTree;
import com.intellij.openapi.application.ApplicationManager;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

final class TaskSynchronizer {
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private volatile long lastGetTaskRequest = 0L;
   private final long getTaskRequestGap = 15000L;
   private volatile long lastStatusRequest = 0L;
   private final long statusRequestGap = 30000L;

   public void synchronizeTasks() {
      ApplicationManager.getApplication().executeOnPooledThread(() -> this.synchronizeTasksBlocking(false));
   }

   public void synchronizeTasksBlocking() {
      this.synchronizeTasksBlocking(false);
   }

   public boolean synchronizeTasksBlocking(boolean force) {
      return this.synchronizeTasksBlocking(force, false);
   }

   public boolean synchronizeTasksBlocking(boolean force, boolean courseChanged) {
      long currentTime = new Date().getTime();
      if (!force && !SyncCooldown.expired(currentTime, this.lastGetTaskRequest, 15000L)) {
         this.LOG
            .log(Level.INFO, "Task tree request skipped: cooldown, " + SyncCooldown.remainingSeconds(currentTime, this.lastGetTaskRequest, 15000L) + "s left");
         return false;
      }

      this.lastGetTaskRequest = currentTime;
      long bornAt = taskDispatcher().sessionGeneration();
      if (LazyTreeMode.isEnabled()) {
         TaskTree skeleton = CourseSkeletonLoader.load();
         if (TaskTrees.hasLevels(skeleton)) {
            this.applyTaskTree(skeleton, bornAt, currentTime);
            return true;
         }

         if (!courseChanged) {
            this.lastGetTaskRequest = SyncCooldown.releaseIfMine(this.lastGetTaskRequest, currentTime);
            this.LOG.log(Level.WARNING, "Course skeleton did not arrive on refresh; the tree is left as is, the cooldown is lifted");
            return false;
         }

         this.LOG.log(Level.WARNING, "Course skeleton did not arrive while the course changed; falling back to the full tree — the old course must not stay");
      }

      List<TaskInfo> tasksFromServer = PluginHttpClient.getInstance().getTaskMap();
      if (!Objects.isNull(tasksFromServer) && !tasksFromServer.isEmpty()) {
         TaskTree newTaskTree = new TaskTree(tasksFromServer);
         this.applyTaskTree(newTaskTree, bornAt, currentTime);
         return true;
      } else {
         this.lastGetTaskRequest = SyncCooldown.releaseIfMine(this.lastGetTaskRequest, currentTime);
         this.LOG.log(Level.INFO, "Task tree request returned nothing — the tree is left untouched, the cooldown is lifted so the next reason can try again");
         return false;
      }
   }

   public void synchronizeTasksLight(Task currentTask) {
      long bornAt = taskDispatcher().sessionGeneration();
      ApplicationManager.getApplication()
         .executeOnPooledThread(
            () -> this.applyStatuses(
               PluginHttpClient.getInstance().getTaskStatuses(currentTask.getKey()), "quest of " + currentTask.getKey(), false, bornAt, 0L
            )
         );
   }

   public void synchronizeAllStatuses() {
      this.synchronizeAllStatuses("whole course");
   }

   public boolean synchronizeAllStatuses(String reason) {
      return this.synchronizeAllStatuses(reason, false);
   }

   public boolean synchronizeAllStatuses(String reason, boolean force) {
      long now = new Date().getTime();
      if (!force && !SyncCooldown.expired(now, this.lastStatusRequest, 30000L)) {
         this.LOG
            .log(
               Level.INFO,
               "Task statuses request skipped: cooldown, "
                  + SyncCooldown.remainingSeconds(now, this.lastStatusRequest, 30000L)
                  + "s left (asked by "
                  + reason
                  + ")"
            );
         return false;
      } else {
         long thisRequest = now;
         this.lastStatusRequest = thisRequest;
         long bornAt = taskDispatcher().sessionGeneration();
         ApplicationManager.getApplication()
            .executeOnPooledThread(
               () -> {
                  List<TaskStatusUpdateInfo> statuses = null;

                  try {
                     statuses = PluginHttpClient.getInstance().getAllTaskStatuses();
                  } catch (Throwable failure) {
                     this.LOG.log(Level.WARNING, "Task statuses request failed (asked by " + reason + ")", failure);
                  }

                  if (!Objects.isNull(statuses) && !statuses.isEmpty()) {
                     if (!stillWanted(bornAt)) {
                        this.lastStatusRequest = SyncCooldown.releaseIfMine(this.lastStatusRequest, thisRequest);
                        this.LOG
                           .log(
                              Level.INFO,
                              "Task statuses ("
                                 + reason
                                 + ") were born on generation "
                                 + bornAt
                                 + " and arrived after a re-login; dropped before probing uncovered quests, the cooldown is lifted so the new student can ask at once"
                           );
                     } else {
                        this.applyStatuses(this.withUncoveredQuests(statuses), reason, true, statuses.size(), bornAt, thisRequest);
                     }
                  } else {
                     if (this.lastStatusRequest == thisRequest) {
                        this.lastStatusRequest = 0L;
                     }

                     this.LOG.log(Level.INFO, "Task statuses did not arrive; the cooldown is lifted so the next reason can try again");
                  }
               }
            );
         return true;
      }
   }

   private List<TaskStatusUpdateInfo> withUncoveredQuests(List<TaskStatusUpdateInfo> statuses) {
      if (!Objects.isNull(statuses) && !statuses.isEmpty()) {
         TaskTree tree = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getTaskTree();
         List<String> covered = statuses.stream().filter(Objects::nonNull).map(s -> s.key).collect(Collectors.toList());
         List<String> probes = UncoveredQuests.probeKeys(tree, covered);
         if (probes.isEmpty()) {
            return statuses;
         }

         List<TaskStatusUpdateInfo> all = new ArrayList<>(statuses);

         for (String probe : probes) {
            List<TaskStatusUpdateInfo> extra = PluginHttpClient.getInstance().getTaskStatuses(probe);
            if (Objects.nonNull(extra)) {
               all.addAll(extra);
            }
         }

         this.LOG.log(Level.INFO, "Task statuses: " + probes.size() + " quest(s) were not covered by the whole-course response and were requested separately");
         return all;
      } else {
         return statuses;
      }
   }

   private static TaskDispatcher taskDispatcher() {
      return (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
   }

   private static boolean stillWanted(long bornAt) {
      return !PluginUnload.unloading() && taskDispatcher().treeIsStillWanted(bornAt);
   }

   private void applyStatuses(List<TaskStatusUpdateInfo> statusesFromServer, String what, boolean wholeCourse, long bornAt, long myMark) {
      this.applyStatuses(statusesFromServer, what, wholeCourse, Objects.isNull(statusesFromServer) ? 0 : statusesFromServer.size(), bornAt, myMark);
   }

   private void applyStatuses(List<TaskStatusUpdateInfo> statusesFromServer, String what, boolean wholeCourse, int wholeCourseSize, long bornAt, long myMark) {
      if (!Objects.isNull(statusesFromServer) && !statusesFromServer.isEmpty()) {
         ApplicationManager.getApplication()
            .invokeLater(
               () -> {
                  if (!stillWanted(bornAt)) {
                     this.lastStatusRequest = SyncCooldown.releaseIfMine(this.lastStatusRequest, myMark);
                     this.LOG
                        .log(
                           Level.INFO,
                           "Task statuses (" + what + ") were born on generation " + bornAt + " and arrived after a re-login; dropped, the cooldown is lifted"
                        );
                  } else {
                     CourseStatusIndex index = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getStatusIndex();
                     TaskTree taskTree = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getTaskTree();
                     List<String> verdictsBefore = TreeNodeVisibility.questVerdicts(taskTree, index);
                     int indexed = wholeCourse ? index.replaceAll(statusesFromServer, wholeCourseSize) : index.mergePartial(statusesFromServer);
                     if (Objects.isNull(taskTree)) {
                        this.LOG
                           .log(Level.INFO, "Task statuses arrived while there is no tree: " + indexed + " kept in the course index, nothing to lay out yet");
                     } else {
                        StatusRefresh refresh = taskTree.refreshTaskStatuses(statusesFromServer);
                        int applied = refresh.applied();
                        if (StatusArrival.shouldRebuildTree(verdictsBefore, TreeNodeVisibility.questVerdicts(taskTree, index))) {
                           this.LOG.log(Level.INFO, "Task statuses (" + what + "): the tree's verdict on its quests changed; rebuilding");
                           ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).notifyTaskFiltersApplied();
                        } else {
                           int relabeled = ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class))
                              .notifyLevelLabelsChanged();
                           if (relabeled > 0) {
                              this.LOG.log(Level.INFO, "Task statuses (" + what + "): " + relabeled + " level label(s) updated in place");
                           }
                        }

                        ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).notifyTaskStatusesChanged(refresh.changed());
                        if (!refresh.changed().isEmpty()) {
                           this.LOG.log(Level.INFO, "Task statuses (" + what + "): " + refresh.changed().size() + " task(s) changed and were repainted");
                        }

                        if (applied == 0 && indexed > 0) {
                           this.LOG.log(Level.INFO, "Task statuses (" + what + "): " + indexed + " kept in the course index; the tree holds no tasks yet");
                        } else if (applied < statusesFromServer.size()) {
                           this.LOG
                              .log(
                                 Level.INFO,
                                 "Task statuses (" + what + "): applied " + applied + " of " + statusesFromServer.size() + " — the tree is behind the server"
                              );
                        }

                        ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).notifyStatusesLanded();
                        ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).repaintTaskTreeView();
                     }
                  }
               },
               PluginUnload.EXPIRED
            );
      }
   }

   private void applyTaskTree(TaskTree newTaskTree, long bornAt, long myMark) {
      ApplicationManager.getApplication().invokeLater(() -> {
         if (!stillWanted(bornAt)) {
            this.lastGetTaskRequest = SyncCooldown.releaseIfMine(this.lastGetTaskRequest, myMark);
            this.LOG.log(Level.INFO, "Task tree was born on generation " + bornAt + " and arrived after a re-login; dropped, the cooldown is lifted");
         } else {
            UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
            MyTree live = repaintService.getMyTree();
            MyTree myTree = Objects.nonNull(live) && live.isShowing() ? live : null;
            if (Objects.nonNull(myTree)) {
               myTree.setTaskTree(newTaskTree);
               myTree.refreshRoot();
               repaintService.repaintTaskTreeView();
            }

            ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).setTaskTree(newTaskTree);
            if (Objects.isNull(myTree)) {
               repaintService.rebuildTaskPane();
            }
         }
      }, PluginUnload.EXPIRED);
   }
}
