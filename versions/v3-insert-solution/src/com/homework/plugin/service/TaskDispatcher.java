package com.homework.plugin.service;

import com.homework.plugin.client.FilesAnswer;
import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.TaskByKeyAnswer;
import com.homework.plugin.client.TaskTemplate;
import com.homework.plugin.client.dto.TaskConditionInfo;
import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.client.dto.TaskTemplateInfo;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.client.dto.v2.TaskFilesV2;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorAnnounce;
import com.homework.plugin.northpanel.NorthPanelVisualisationMode;
import com.homework.plugin.panel.ConditionPanel;
import com.homework.plugin.popup.PluginPopupFactory;
import com.homework.plugin.popup.solved.SolvedPopupOnSwitch;
import com.homework.plugin.service.lang.LayoutMemory;
import com.homework.plugin.service.lang.LinkDownload;
import com.homework.plugin.service.lang.PartFolderWrite;
import com.homework.plugin.service.lang.PartWriteV2;
import com.homework.plugin.service.lang.TaskFileModes;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskOpenedHook;
import com.homework.plugin.service.lang.TaskSwitchHook;
import com.homework.plugin.service.lang.V2Layout;
import com.homework.plugin.service.shared.SettingsReadResult;
import com.homework.plugin.service.shared.SharedFiles;
import com.homework.plugin.service.shared.SharedSettings;
import com.homework.plugin.service.shared.SharedSettingsPublisher;
import com.homework.plugin.task.Course2026Folders;
import com.homework.plugin.task.CourseStatusIndex;
import com.homework.plugin.task.CurrentTaskCache;
import com.homework.plugin.task.LazyTreeMode;
import com.homework.plugin.task.LevelPageMerge;
import com.homework.plugin.task.PartKey;
import com.homework.plugin.task.PartsByStatus;
import com.homework.plugin.task.SessionGeneration;
import com.homework.plugin.task.SharedTaskKey;
import com.homework.plugin.task.SharedTaskLookup;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskFolder;
import com.homework.plugin.task.TaskRebind;
import com.homework.plugin.task.TaskStatus;
import com.homework.plugin.task.TaskToOpen;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.task.TaskTrees;
import com.homework.plugin.toolwindow.filestree.TaskFilesTree;
import com.homework.plugin.ui.FileProtocolTexts;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.ui.RunTexts;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.PopupShow;
import com.homework.plugin.util.SafeCallback;
import com.homework.plugin.util.VfsLookup;
import com.homework.plugin.util.WeakListeners;
import com.homework.plugin.visualtree.MyTree;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.openapi.vfs.VirtualFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class TaskDispatcher {
   private final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   private final PluginRegistry registry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private volatile TaskTree taskTree;
   private final SessionGeneration sessionGeneration = new SessionGeneration();
   private volatile boolean taskTreeShown = true;
   private final CourseStatusIndex statusIndex = new CourseStatusIndex();
   private volatile Task currentTask;
   private volatile boolean currentTaskShown;
   private final PluginPopupFactory popupFactory = PluginPopupFactory.getInstance();
   private final WeakListeners<TaskDispatcher.TaskSelectedListener> taskSelectedListeners = new WeakListeners<>();
   private final WeakListeners<TaskDispatcher.TaskDeselectedListener> taskDeselectedListeners = new WeakListeners<>();
   private final WeakListeners<TaskDispatcher.TaskStatusListener> taskStatusListeners = new WeakListeners<>();
   private final WeakListeners<TaskDispatcher.TaskFilesOnDiskListener> taskFilesOnDiskListeners = new WeakListeners<>();
   private final SharedTaskKey sharedTaskKey = new SharedTaskKey(this::readSharedTaskKey);
   private JBPopup solvedPopup;
   private String solvedPopupKey;
   private final Set<String> partsResetThisSession = ConcurrentHashMap.newKeySet();
   private final AtomicBoolean sharedTaskInFlight = new AtomicBoolean(false);
   private volatile boolean treeCameFromServer;

   public Task peekCurrentTask() {
      return this.currentTask;
   }

   public Task getCurrentTask() {
      if (CurrentTaskCache.isStale(this.currentTask != null, this.settings.getCurrentTaskKey())) {
         this.LOG.log(Level.INFO, "Current task cache is stale (no task key in the state) — forgetting it");
         this.currentTask = null;
         this.currentTaskShown = false;
      }

      if (this.currentTask == null) {
         TaskTree taskTree = this.getTaskTree();
         if (taskTree == null) {
            return null;
         }

         String shared = this.sharedTaskKey.peek();
         if (SharedTaskKey.defersToPanel(shared, this.settings.getCurrentTaskKey())) {
            return null;
         }

         String chosen = TaskToOpen.decide(shared, this.settings.getCurrentTaskKey(), taskTree.getTasks().stream().map(Task::getKey).toList());
         if (chosen == null) {
            return null;
         }

         this.currentTask = taskTree.getTaskByTaskKey(chosen);
         if (this.currentTask != null) {
            this.sharedTaskKey.takeIf(chosen);
         }
      }

      return this.currentTask;
   }

   public boolean openSharedTaskIfAny(TaskTree tree) {
      if (this.currentTask != null) {
         return false;
      }

      String sharedKey = this.sharedTaskKey.peek();
      String chosen = TaskToOpen.decide(sharedKey, this.settings.getCurrentTaskKey(), tree.getTasks().stream().map(Task::getKey).toList());
      Task task = chosen == null ? null : tree.getTaskByTaskKey(chosen);
      if (task == null) {
         if (!LazyTreeMode.isEnabled()) {
            if (TaskTrees.isUsable(tree)) {
               this.sharedTaskKey.discardIf(sharedKey);
            }

            return false;
         } else {
            return this.openSharedTaskFromServer(sharedKey);
         }
      } else {
         this.LOG.log(Level.INFO, "Opening task from the shared settings file: " + chosen);
         String key = chosen;
         ApplicationManager.getApplication().invokeLater(() -> {
            Project project = this.registry.getCurrentProject();
            if (project != null && !project.isDisposed() && this.currentTask == null) {
               this.taskSelected(task);
               this.loadConditionIfMissing(task);
               this.sharedTaskKey.takeIf(key);
               MyTree myTree = ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).getMyTree();
               if (myTree != null) {
                  myTree.revealTask(key);
               }
            }
         }, PluginUnload.EXPIRED);
         return true;
      }
   }

   private boolean openSharedTaskFromServer(String sharedKey) {
      String chosen = TaskToOpen.decideWithoutTree(sharedKey, this.settings.getCurrentTaskKey());
      if (!SharedTaskLookup.shouldRequest(LazyTreeMode.isEnabled(), chosen, this.currentTask != null, false)) {
         return false;
      } else {
         OptionalInt level = SharedTaskLookup.levelToRequest(chosen);
         if (level.isEmpty()) {
            this.LOG.log(Level.INFO, "Shared task " + chosen + " has no readable level in its key; not opening it");
            this.sharedTaskKey.takeIf(chosen);
            return false;
         } else if (!this.sharedTaskInFlight.compareAndSet(false, true)) {
            this.LOG.log(Level.INFO, "Shared task request is already in flight; not asking again");
            return false;
         } else {
            long bornAt = this.sessionGeneration();
            ApplicationManager.getApplication()
               .executeOnPooledThread(
                  () -> {
                     List<TaskInfo> fromServer;
                     try {
                        fromServer = PluginHttpClient.getInstance().getLevelTasksAcrossQuests(level.getAsInt());
                     } catch (Throwable failure) {
                        this.sharedTaskInFlight.set(false);
                        this.LOG.log(Level.WARNING, "Cannot request level " + level.getAsInt() + " for the shared task " + chosen, failure);
                        return;
                     }

                     if (fromServer == null) {
                        this.sharedTaskInFlight.set(false);
                        this.LOG
                           .log(
                              Level.WARNING,
                              "Cannot request level "
                                 + level.getAsInt()
                                 + " for the shared task "
                                 + chosen
                                 + ": no answer from the server; the key is kept for the next try"
                           );
                     } else if (!this.treeIsStillWanted(bornAt)) {
                        this.sharedTaskInFlight.set(false);
                        this.LOG.log(Level.INFO, "Shared task " + chosen + ": the session changed while the level was loading; ignoring the answer");
                     } else {
                        TaskInfo info = SharedTaskLookup.pickInfo(fromServer, chosen);
                        Task task = SharedTaskLookup.pick(fromServer, chosen);
                        if (task == null && SharedTaskLookup.asksByKeyAfterMiss(chosen)) {
                           this.requestSharedTaskByKey(chosen, level.getAsInt(), bornAt);
                        } else if (task == null) {
                           this.sharedTaskInFlight.set(false);
                           this.LOG.log(Level.INFO, "Shared task " + chosen + " was not found on level " + level.getAsInt());
                           ApplicationManager.getApplication().invokeLater(() -> {
                              if (this.treeIsStillWanted(bornAt) && this.sharedKeyWasChosen(chosen)) {
                                 this.sharedTaskKey.discardIf(chosen);
                                 String ours = this.settings.getCurrentTaskKey();
                                 if (this.currentTask == null && ours != null && !ours.equals(chosen)) {
                                    this.LOG.log(Level.INFO, "Falling back to our own last task " + ours);
                                    this.openSharedTaskFromServer(null);
                                 }
                              }
                           }, PluginUnload.EXPIRED);
                        } else {
                           ApplicationManager.getApplication()
                              .invokeLater(
                                 () -> {
                                    try {
                                       Project project = this.registry.getCurrentProject();
                                       if (project == null || project.isDisposed() || !this.treeIsStillWanted(bornAt)) {
                                          this.LOG.log(Level.INFO, "Shared task " + chosen + " is not opened: the project or session is gone");
                                          return;
                                       }

                                       if (!SharedTaskLookup.studentOpenedAnother(
                                          this.currentTask == null ? null : this.currentTask.getKey(), this.currentTaskShown, chosen
                                       )) {
                                          this.LOG.log(Level.INFO, "Opening task from the shared settings file via a level request: " + chosen);
                                          this.taskSelected(task);
                                          this.loadConditionIfMissing(task);
                                          this.sharedTaskKey.takeIf(chosen);
                                          this.attachSharedTaskLevel(info);
                                          return;
                                       }

                                       this.sharedTaskKey.takeIf(chosen);
                                       this.LOG.log(Level.INFO, "Shared task " + chosen + " is not opened: the student already opened another one");
                                    } finally {
                                       this.sharedTaskInFlight.set(false);
                                    }
                                 },
                                 PluginUnload.EXPIRED
                              );
                        }
                     }
                  }
               );
            return true;
         }
      }
   }

   private void requestSharedTaskByKey(String chosen, int keyLevel, long bornAt) {
      this.LOG
         .log(
            Level.INFO,
            "Shared task " + chosen + " is not on level " + keyLevel + " of any quest (a 2026 course numbers levels through its modules); asking for it by key"
         );

      TaskByKeyAnswer answer;
      try {
         answer = PluginHttpClient.getInstance().getTaskByKey(chosen);
      } catch (Throwable failure) {
         this.sharedTaskInFlight.set(false);
         this.LOG.log(Level.WARNING, "Cannot request the shared task " + chosen + " by key", failure);
         return;
      }

      ApplicationManager.getApplication().invokeLater(() -> this.landSharedTaskByKey(chosen, answer, bornAt), PluginUnload.EXPIRED);
   }

   private void landSharedTaskByKey(String chosen, TaskByKeyAnswer answer, long bornAt) {
      boolean fallBack = false;

      try {
         Project project = this.registry.getCurrentProject();
         if (project == null || project.isDisposed() || !this.treeIsStillWanted(bornAt)) {
            this.LOG.log(Level.INFO, "Shared task " + chosen + " is not opened: the project or session is gone");
            return;
         }

         switch (SharedTaskLookup.judgeByKey(answer, chosen, this.getTaskTree())) {
            case KEEP_KEY:
               this.LOG.log(Level.INFO, "Shared task " + chosen + ": no answer to the request by key; the key is kept for the next try");
               break;
            case SPEND_KEY:
               this.LOG.log(Level.INFO, "Shared task " + chosen + " is unknown to the server or lies outside the quests of this tree; not opening it");
               if (this.sharedKeyWasChosen(chosen)) {
                  this.sharedTaskKey.discardIf(chosen);
                  String ours = this.settings.getCurrentTaskKey();
                  fallBack = this.currentTask == null && ours != null && !ours.equals(chosen);
               }
               break;
            case OPEN:
               if (SharedTaskLookup.studentOpenedAnother(this.currentTask == null ? null : this.currentTask.getKey(), this.currentTaskShown, chosen)) {
                  this.sharedTaskKey.takeIf(chosen);
                  this.LOG.log(Level.INFO, "Shared task " + chosen + " is not opened: the student already opened another one");
               } else {
                  Task task = SharedTaskLookup.pick(List.of(answer.task()), chosen);
                  this.LOG.log(Level.INFO, "Opening task from the shared settings file via a request by key: " + chosen);
                  this.taskSelected(task);
                  this.loadConditionIfMissing(task);
                  this.sharedTaskKey.takeIf(chosen);
                  this.attachSharedTaskLevel(answer.task());
               }
         }
      } finally {
         this.sharedTaskInFlight.set(false);
      }

      if (fallBack) {
         this.LOG.log(Level.INFO, "Falling back to our own last task " + this.settings.getCurrentTaskKey());
         this.openSharedTaskFromServer(null);
      }
   }

   private void attachSharedTaskLevel(TaskInfo info) {
      SharedTaskLookup.LevelToAttach target = SharedTaskLookup.levelToAttach(info);
      if (target == null) {
         this.LOG
            .log(Level.INFO, "Shared task " + (info == null ? null : info.key) + ": no quest key or level in its record; the tree keeps its skeleton level");
      } else {
         long bornAt = this.sessionGeneration();
         ApplicationManager.getApplication()
            .executeOnPooledThread(
               () -> {
                  List<TaskInfo> page;
                  try {
                     page = PluginHttpClient.getInstance().getLevelTasks(target.questServerKey(), target.level());
                  } catch (Throwable failure) {
                     this.LOG
                        .log(Level.WARNING, "Shared task " + info.key + ": cannot load its level " + target.questServerKey() + "#" + target.level(), failure);
                     return;
                  }

                  ApplicationManager.getApplication()
                     .invokeLater(
                        () -> {
                           try {
                              Project project = this.registry.getCurrentProject();
                              if (project == null || project.isDisposed() || !this.treeIsStillWanted(bornAt)) {
                                 this.LOG.log(Level.INFO, "Shared task " + info.key + ": the project or session is gone; its level is not attached");
                                 return;
                              }

                              if (page == null || !LevelPageMerge.merge(this.getTaskTree(), target.questServerKey(), target.level(), page)) {
                                 this.LOG
                                    .log(
                                       Level.INFO,
                                       "Shared task "
                                          + info.key
                                          + ": level "
                                          + target.questServerKey()
                                          + "#"
                                          + target.level()
                                          + " did not arrive or is not in the tree"
                                    );
                                 return;
                              }

                              this.rebindCurrentTask(this.getTaskTree());
                              UIRepaintService repaint = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
                              repaint.notifyTaskFiltersApplied();
                              MyTree tree = repaint.getMyTree();
                              if (tree != null) {
                                 tree.revealTask(info.key);
                              }

                              this.LOG.log(Level.INFO, "Shared task " + info.key + ": its level is in the tree and the task is revealed");
                           } catch (Exception failure) {
                              Failures.logUnlessCancelled(this.LOG, "Shared task " + info.key + ": cannot attach its level", failure);
                           }
                        },
                        PluginUnload.EXPIRED
                     );
               }
            );
      }
   }

   private void loadConditionIfMissing(Task task) {
      if (!Objects.isNull(task) && !Objects.nonNull(task.getConditionHtml())) {
         CompletableFuture<TaskConditionInfo> request = PluginHttpClient.getInstance().getTaskCondition(task.getKey());
         if (!Objects.isNull(request)) {
            request.whenComplete(SafeCallback.guarded("condition for the shared task " + task.getKey(), this.LOG, (info, error) -> {
               if (!Objects.nonNull(error) && !Objects.isNull(info) && !Objects.isNull(info.conditionHtml)) {
                  task.setConditionHtml(info.conditionHtml);
                  task.setRequirements(info.requirements);
                  ApplicationManager.getApplication().invokeLater(() -> {
                     ConditionPanel panel = ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).getConditionPanel();
                     if (ConditionPanel.shows(panel, task)) {
                        panel.notifyTaskChanged(task);
                     }
                  }, ModalityState.any(), PluginUnload.EXPIRED);
                  this.LOG.log(Level.INFO, "Condition loaded for the shared task " + task.getKey());
               } else {
                  this.LOG.log(Level.INFO, "Condition for task " + task.getKey() + " is unavailable, telling the panel so");
                  ApplicationManager.getApplication().invokeLater(() -> {
                     ConditionPanel panel = ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).getConditionPanel();
                     if (ConditionPanel.shows(panel, task)) {
                        panel.conditionUnavailable();
                     }
                  }, ModalityState.any(), PluginUnload.EXPIRED);
               }
            }));
         }
      }
   }

   private boolean sharedKeyWasChosen(String chosen) {
      return chosen != null && chosen.equals(this.sharedTaskKey.peek());
   }

   private String readSharedTaskKey() {
      try {
         if (SharedFiles.settings().read() instanceof SettingsReadResult.Ok ok) {
            return SharedSettings.get(ok.settings(), "currentTaskKey");
         }
      } catch (Exception e) {
         this.LOG.log(Level.WARNING, "Cannot read the current task from the shared settings file", e);
      }

      return null;
   }

   public void setCurrentTask(Task currentTask) {
      TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(TaskFilesService.class);
      TaskSwitchHook.run(taskFilesService == null ? null : taskFilesService::postSaveFilesAction, this.currentTask, currentTask, this.LOG);
      this.currentTask = currentTask;
      this.currentTaskShown = currentTask != null;
      this.closeSolvedPopupOfAnother(currentTask);
      PluginToolWindowManager.getInstance().forgetConditionMark();
      this.settings.setCurrentTaskKey(currentTask == null ? null : currentTask.getKey());
      this.publishCurrentTask(currentTask, taskFilesService);
   }

   private void publishCurrentTask(Task task, TaskFilesService taskFilesService) {
      if (task != null) {
         try {
            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("currentTaskKey", task.getKey());
            fields.put("currentTaskDir", this.taskDirectoryOrNull(task, taskFilesService));
            fields.put("projectRoot", this.projectRootOrNull());
            ((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).publish(fields);
            this.sharedTaskKey.take();
            MentorAnnounce.refreshLater();
         } catch (Exception e) {
            this.LOG.log(Level.WARNING, "Cannot publish current task to the shared settings file", e);
         }
      }
   }

   private String taskDirectoryOrNull(Task task, TaskFilesService taskFilesService) {
      if (taskFilesService == null) {
         return null;
      }

      try {
         Path path = taskFilesService.getTaskFilesRootPath(task);
         return path != null && Files.exists(path) ? path.toString() : null;
      } catch (Exception e) {
         return null;
      }
   }

   private String projectRootOrNull() {
      try {
         String root = ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).getProjectFilePathAsString();
         return root != null && !root.contains("null") ? root : null;
      } catch (Exception e) {
         return null;
      }
   }

   public void openTaskDirectly(Task task) {
      this.taskSelected(task);
      this.loadConditionIfMissing(task);
   }

   public void openTaskFromServer(Task task, TaskInfo info) {
      this.openTaskDirectly(task);
      this.attachSharedTaskLevel(info);
   }

   public void taskConditionSelected(Task task) {
      JBPopup taskPreviewPopup = this.popupFactory.createTaskPreviewPopup(task);
      this.registry.setActivePopup(taskPreviewPopup);
      taskPreviewPopup.showInFocusCenter();
   }

   public void taskSolved(Task task, TaskRunResult.TaskValidationResult validationResult) {
      this.taskSolved(task, validationResult, true);
   }

   public void taskSolved(Task task, TaskRunResult.TaskValidationResult validationResult, boolean mayRearrangeWorkplace) {
      this.repaintService.repaintTaskTreeView();
      this.repaintService.notifyTaskFiltersApplied();
      Task shownNow = this.getCurrentTask();
      boolean studentIsHere = shownNow != null && task != null && Objects.equals(shownNow.getKey(), task.getKey());
      JBPopup taskSolvedPopup = this.popupFactory.createTaskSolvedPopup(task, validationResult, studentIsHere);
      MeProfile meProfile = this.settings.getMeProfile();
      if (Objects.nonNull(meProfile)) {
         int matter = meProfile.blackMatter == null ? 0 : meProfile.blackMatter;
         meProfile.blackMatter = matter + (validationResult.rewardDarkMatter == null ? 0 : validationResult.rewardDarkMatter);
         this.settings.setMeProfile(meProfile);
      }

      this.registry.setActivePopup(taskSolvedPopup);
      this.solvedPopup = taskSolvedPopup;
      this.solvedPopupKey = task == null ? null : task.getKey();
      PopupShow.later(taskSolvedPopup, JBPopup::showInFocusCenter);
      this.changeTaskStatus(task, TaskStatus.SOLVED);
      if (!mayRearrangeWorkplace) {
         this.LOG
            .log(Level.INFO, "Task " + task.getKey() + " is counted as solved, but the workplace is left as it is: the student is working on something else");
      }
   }

   private void closeSolvedPopupOfAnother(Task now) {
      JBPopup popup = this.solvedPopup;
      if (popup != null && SolvedPopupOnSwitch.closes(this.solvedPopupKey, now == null ? null : now.getKey())) {
         this.solvedPopup = null;
         this.solvedPopupKey = null;
         if (!popup.isDisposed()) {
            ApplicationManager.getApplication().invokeLater(popup::cancel, PluginUnload.EXPIRED);
         }
      }
   }

   public void closeSolvedPopup() {
      JBPopup popup = this.solvedPopup;
      this.solvedPopup = null;
      this.solvedPopupKey = null;
      if (popup != null && !popup.isDisposed()) {
         popup.cancel();
      }
   }

   public void processChangeTask() {
      this.repaintService.setCurrentVisualisationMode(NorthPanelVisualisationMode.TASK_SELECTION);
      this.repaintService.hideTaskFilesView();
      this.taskDeselectedListeners.forEach(listener -> listener.taskDeselected(this.getCurrentTask()));
      this.setCurrentTask(null);
      PluginToolWindowManager.getInstance().hideConditionToolWindow();
      PluginToolWindowManager.getInstance().showTaskToolWindow();
   }

   public void taskSelected(Task task) {
      this.taskSelected(task, PartsByStatus.Route.OPEN);
   }

   public void taskSelected(Task requested, PartsByStatus.Route route) {
      Task task = this.partToShow(requested, route);
      if (PartsByStatus.loadsCondition(route, task != requested)) {
         this.loadConditionIfMissing(task);
      }

      this.taskDeselectedListeners.forEach(listener -> listener.taskDeselected(this.currentTask));
      Task previousTask = this.getCurrentTask();
      this.setCurrentTask(task);
      Task newTask = this.getCurrentTask();
      this.taskSelectedListeners.forEach(listener -> listener.taskSelected(this.currentTask));
      PartsByStatus.Decision parts = this.partsDecision(task, route);
      BigTasksService bigTasks = (BigTasksService)ApplicationManager.getApplication().getService(BigTasksService.class);
      if (parts.kind() == PartsByStatus.Kind.LEGACY) {
         if (bigTasks.beforeOpening(task, this.taskFilesService.taskFolder(task))) {
            this.taskFilesService.downloadTaskFiles(task, new TaskDispatcher.DownloadTaskFilesCallback(task));
         } else {
            this.showFilesFromDisk(task);
         }
      } else {
         bigTasks.forgetOwnPartsAfter(parts.forgetMarksAfter());
         if (parts.kind() == PartsByStatus.Kind.DISK) {
            this.showFilesFromDisk(task);
         } else {
            this.taskFilesService.downloadTaskFiles(partToRequest(task, parts.requestKey()), new TaskDispatcher.PartFilesCallback(task, parts));
         }
      }

      PluginToolWindowManager.getInstance().showConditionToolWindow();
      PluginToolWindowManager.getInstance().showConditionTab();
      if (((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().isNoviceMode()) {
         PluginToolWindowManager.getInstance().showTaskToolWindow();
      } else {
         PluginToolWindowManager.getInstance().showProjectToolWindow();
      }

      this.repaintService.repaintTaskConditionPanel(task);
      this.repaintService.setCurrentVisualisationMode(NorthPanelVisualisationMode.TASK_SOLVING);
      this.repaintService.repaintTaskStyleCheckPanel(task, null);
      TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(TaskFilesService.class);
      TaskSwitchHook.run(taskFilesService == null ? null : taskFilesService::postSaveFilesAction, previousTask, newTask, this.LOG);
   }

   private void showFilesFromDisk(Task task) {
      Thread thread = new Thread(new TaskDispatcher.CloseFilesAndOpenCurrentTaskProcess(task), "CloseFilesAndOpenCurrentTaskProcess");
      thread.start();
      VirtualFile packageRootFile = this.taskFilesService.getTaskFilesRootVirtualFile(task);
      if (packageRootFile != null) {
         this.repaintService.showTaskFilesView();
         this.repaintService.registerTaskFilesTree(new TaskFilesTree(this.registry.getCurrentProject(), packageRootFile));
         this.repaintService.repaintTaskFilesView();
      } else {
         this.LOG.log(Level.WARNING, "Package rootFile is null");
      }
   }

   private Task partToShow(Task requested, PartsByStatus.Route route) {
      String key = PartsByStatus.openKey(requested.getKey(), route, PartsByStatus.enabled());
      if (Objects.equals(key, requested.getKey())) {
         return requested;
      }

      TaskTree tree = this.getTaskTree();
      Task first = tree == null ? null : tree.getTaskByTaskKey(key);
      this.LOG
         .log(
            Level.INFO,
            "Part opening after a reset of "
               + requested.getKey()
               + ": "
               + (first != null ? "opening the first part " + key : "the first part " + key + " is not in the tree; reopening the reset part")
         );
      return first != null ? first : requested;
   }

   private PartsByStatus.Decision partsDecision(Task task, PartsByStatus.Route route) {
      boolean enabled = PartsByStatus.enabled();
      if (enabled && PartKey.isPart(task.getKey())) {
         BigTasksService bigTasks = (BigTasksService)ApplicationManager.getApplication().getService(BigTasksService.class);
         PartsByStatus.Decision decision = PartsByStatus.decideFromSources(
            task.getKey(),
            task.getTaskStatus(),
            this.treeStatuses(),
            this.indexStatuses(),
            this.resetThisSession(task.getKey()),
            this.taskFilesService.taskFolder(task),
            bigTasks::isMarked,
            route,
            true
         );
         this.LOG.log(Level.INFO, "Part " + task.getKey() + " (" + route + "): " + decision);
         if (PartsByStatus.savesDocuments(decision.kind())) {
            this.saveDocumentsBeforeReadingFolder();
         }

         return decision;
      } else {
         return PartsByStatus.decide(task.getKey(), Map.of(), TaskFolder.UNKNOWN, key -> false, route, enabled);
      }
   }

   private void saveDocumentsBeforeReadingFolder() {
      if (!ApplicationManager.getApplication().isDispatchThread()) {
         this.LOG.log(Level.INFO, "A part is opened off the event thread: editor documents are not saved before reading its folder");
      } else {
         ApplicationManager.getApplication().runWriteAction(() -> FileDocumentManager.getInstance().saveAllDocuments());
      }
   }

   private Map<String, TaskStatus> treeStatuses() {
      TaskTree tree = this.getTaskTree();
      return PartsByStatus.fromTasks(tree == null ? null : tree.getTasks());
   }

   private Map<String, TaskStatus> indexStatuses() {
      return PartsByStatus.fromIndex(this.statusIndex.knownKeys(), this.statusIndex::statusOf);
   }

   public void partsResetOnServer(String key) {
      if (PartKey.isPart(key)) {
         this.partsResetThisSession.add(PartKey.withoutSuffix(key));
      }
   }

   private boolean resetThisSession(String key) {
      return PartKey.isPart(key) && this.partsResetThisSession.contains(PartKey.withoutSuffix(key));
   }

   public boolean warnsOnValidate(Task task) {
      return PartKey.isPart(task.getKey())
         && PartsByStatus.warnsOnValidate(
            task.getKey(),
            task.getTaskStatus(),
            this.treeStatuses(),
            this.indexStatuses(),
            this.resetThisSession(task.getKey()),
            ((BigTasksService)ApplicationManager.getApplication().getService(BigTasksService.class))::isMarked,
            PartsByStatus.enabled()
         );
   }

   private static Task partToRequest(Task opened, String requestKey) {
      if (Objects.equals(opened.getKey(), requestKey)) {
         return opened;
      }

      Task request = new Task();
      request.setKey(requestKey);
      return request;
   }

   public void changeTaskStatus(Task task, TaskStatus newStatus) {
      task.setTaskStatus(newStatus);
      Task inTree = this.getTaskTree() == null ? null : this.getTaskTree().getTaskByTaskKey(task.getKey());
      if (inTree != null && inTree != task) {
         inTree.setTaskStatus(newStatus);
      }

      this.taskStatusListeners.forEach(taskStatusListener -> taskStatusListener.statusChanged(task, newStatus));
   }

   public void notifyTaskStatusesChanged(List<Task> changed) {
      if (changed != null && !changed.isEmpty()) {
         for (Task task : changed) {
            this.taskStatusListeners.forEach(listener -> listener.statusChanged(task, task.getTaskStatus()));
         }
      }
   }

   public TaskTree getTaskTree() {
      if (this.taskTree == null) {
         this.taskTree = this.settings.getTaskTree();
         this.treeCameFromServer = false;
      }

      return this.taskTree;
   }

   public boolean taskTreeCameFromServer() {
      return this.treeCameFromServer;
   }

   public void taskTreeIsOnScreen(boolean shown) {
      if (this.taskTreeShown != shown) {
         this.LOG.log(Level.INFO, "Task pane now shows " + (shown ? "the tree" : "a placeholder"));
      }

      this.taskTreeShown = shown;
   }

   public boolean taskTreeIsOnScreen() {
      return this.taskTreeShown;
   }

   public long sessionGeneration() {
      return this.sessionGeneration.current();
   }

   public boolean treeIsStillWanted(long bornAt) {
      return this.sessionGeneration.stillWanted(bornAt);
   }

   public long invalidateSession() {
      long next = this.sessionGeneration.invalidate();
      this.sharedTaskKey.undoDiscard();
      this.LOG.log(Level.INFO, "Session generation is now " + next + ": answers born on the previous session will be dropped");
      return next;
   }

   public CourseStatusIndex getStatusIndex() {
      return this.statusIndex;
   }

   public void setTaskTree(TaskTree taskTree) {
      this.taskTree = taskTree;
      this.treeCameFromServer = taskTree != null;
      this.rebindCurrentTask(taskTree);
      switch (TaskTrees.actionForSaved(taskTree)) {
         case SAVE:
            this.settings.setTaskTree(taskTree);
            break;
         case DROP:
            this.settings.setTaskTree(null);
         case KEEP:
      }
   }

   private void rebindCurrentTask(TaskTree newTree) {
      Task rebound = TaskRebind.rebind(this.currentTask, newTree);
      if (rebound != this.currentTask) {
         this.LOG.log(Level.INFO, "Current task rebound to the new tree: " + rebound.getKey());
         this.currentTask = rebound;
      }
   }

   public void cleanupAfterLogout() {
      this.taskTree = null;
      this.settings.setTaskTree(null);
      this.currentTask = null;
      this.currentTaskShown = false;
      PluginToolWindowManager.getInstance().forgetConditionMark();
      this.sharedTaskKey.reset();
      this.invalidateSession();
      this.statusIndex.clear();
      this.partsResetThisSession.clear();
      this.taskTreeShown = false;
      this.treeCameFromServer = false;
      Course2026Folders.publish(null);
   }

   public void addTaskSelectedListener(TaskDispatcher.TaskSelectedListener listener) {
      this.taskSelectedListeners.add(listener);
   }

   public void addTaskDeselectedListener(TaskDispatcher.TaskDeselectedListener listener) {
      this.taskDeselectedListeners.add(listener);
   }

   public void addTaskStatusListener(TaskDispatcher.TaskStatusListener listener) {
      this.taskStatusListeners.add(listener);
   }

   public void addTaskFilesOnDiskListener(TaskDispatcher.TaskFilesOnDiskListener listener) {
      this.taskFilesOnDiskListeners.add(listener);
   }

   public int getTaskSelectedListenersCount() {
      return this.taskSelectedListeners.size();
   }

   private void afterFilesOnDisk(Task task) {
      this.publishCurrentTask(task, this.taskFilesService);
      VirtualFile packageRootFile = this.taskFilesService.getTaskFilesRootVirtualFile(task);
      if (packageRootFile != null) {
         ApplicationManager.getApplication().invokeLater(() -> {
            this.repaintService.showTaskFilesView();
            this.repaintService.registerTaskFilesTree(new TaskFilesTree(this.registry.getCurrentProject(), packageRootFile));
            this.repaintService.repaintTaskFilesView();
            Thread thread = new Thread(new TaskDispatcher.CloseFilesAndOpenCurrentTaskProcess(task), "CloseFilesAndOpenCurrentTaskProcess");
            thread.start();
         }, PluginUnload.EXPIRED);
      } else {
         this.LOG.log(Level.SEVERE, String.format("Error while searching root file of task %s. PackageRootFile is null.", task.getKey()));
      }
   }

   private void fetchLinks(Task task, List<LinkDownload.Link> links, long generation) {
      Project project = this.registry.getCurrentProject();
      if (!links.isEmpty()) {
         if (project == null) {
            this.LOG.log(Level.INFO, "links of " + task.getKey() + " are not fetched: no project (" + links.size() + " link(s))");
         } else {
            Path taskRoot = this.taskFilesService.getTaskFilesRootPath(task);
            String title = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class))
               .getString("file.protocol.links.progress");
            LinkFetch.start(
               project,
               title,
               links,
               taskRoot,
               generation,
               results -> {
                  List<String> notFetched = new ArrayList<>();

                  for (LinkDownload.Result result : results) {
                     if (result.placed()) {
                        TaskFileModes.applyAfterWrite(task.getNormalizedKey(), result.link().target(), this.LOG);
                        VfsLookup.refreshAndFind(result.link().target());
                     } else {
                        notFetched.add(result.link().shown());
                     }
                  }

                  this.LOG
                     .log(
                        Level.INFO,
                        "links of "
                           + task.getKey()
                           + ": "
                           + (results.size() - notFetched.size())
                           + " of "
                           + results.size()
                           + " placed ("
                           + LinkDownload.describe(results)
                           + ")"
                     );
                  if (!notFetched.isEmpty() && !project.isDisposed() && LinkDownload.generation(taskRoot) == generation) {
                     this.warnLinks(task, notFetched);
                  }
               },
               this.LOG
            );
         }
      }
   }

   private void offerHeld(Task task, PartWriteV2.Outcome outcome, long generation) {
      String folder = task.getNormalizedKey();
      if (outcome.busy().isEmpty()) {
         FileProtocolTexts.busyOccasions(folder).forEach(PluginNotifications::expire);
      } else {
         List<PartFolderWrite.Incoming> held = outcome.held();
         boolean studentFiles = held.stream().anyMatch(one -> !one.resource());
         String occasion = studentFiles ? FileProtocolTexts.busyOccasion(folder) : FileProtocolTexts.busyResourcesOccasion(folder);
         PluginNotifications.expire(studentFiles ? FileProtocolTexts.busyResourcesOccasion(folder) : FileProtocolTexts.busyOccasion(folder));
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         List<String> names = outcome.busy().stream().map(name -> RunTexts.shown(name, RunTexts.taskFolder(task.getKey()))).toList();
         Path root = this.taskFilesService.getTaskFilesRootPath(task);
         PluginNotifications.offerOnce(
            occasion,
            localizer.getString("file.protocol.skipped.title"),
            String.format(
               localizer.getString("file.protocol.busy"),
               HtmlSafeText.escape(task.getTitle()),
               FileProtocolTexts.listed(names, HtmlSafeText::escape, localizer.getString("file.protocol.and.more"))
            ),
            localizer.getString("file.protocol.busy.take"),
            () -> {
               if (LinkDownload.generation(root) != generation) {
                  this.LOG.log(Level.INFO, "Held files of " + task.getKey() + " are not replaced: the folder was reset after the notice");
               } else {
                  this.takeServerCode(task, held);
               }
            }
         );
      }
   }

   private void warnFilesFailed(Task task) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginNotifications.warn(
         localizer.getString("task.files.failed.title"), String.format(localizer.getString("task.files.failed"), HtmlSafeText.escape(task.getTitle()))
      );
   }

   private void warnLinks(Task task, List<String> notFetched) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);

      for (FileProtocolTexts.Notice notice : FileProtocolTexts.notices(
         task.getKey(), new V2Layout.Outcome(true, List.of(), Map.of(V2Layout.Reason.LINK, notFetched), 0)
      )) {
         PluginNotifications.warnOnce(
            notice.occasion(),
            localizer.getString(notice.titleKey()),
            String.format(
               localizer.getString(notice.textKey()),
               HtmlSafeText.escape(task.getTitle()),
               FileProtocolTexts.listed(notice.names(), HtmlSafeText::escape, localizer.getString("file.protocol.and.more"))
            )
         );
      }
   }

   private void warnLayout(Task task, V2Layout.Outcome outcome) {
      FileProtocolTexts.staleOccasions(task.getKey(), outcome).forEach(PluginNotifications::expire);
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);

      for (FileProtocolTexts.Notice notice : FileProtocolTexts.notices(task.getKey(), outcome)) {
         PluginNotifications.warnOnce(
            notice.occasion(),
            localizer.getString(notice.titleKey()),
            String.format(
               localizer.getString(notice.textKey()),
               HtmlSafeText.escape(task.getTitle()),
               FileProtocolTexts.listed(notice.names(), HtmlSafeText::escape, localizer.getString("file.protocol.and.more"))
            )
         );
      }
   }

   private void offerServerCode(Task task, List<PartFolderWrite.Incoming> files) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginNotifications.offerOnce(
         PartFolderWrite.offerKey(task.getNormalizedKey()),
         localizer.getString("part.stale.title"),
         String.format(localizer.getString("part.stale"), HtmlSafeText.escape(task.getTitle())),
         localizer.getString("part.stale.take"),
         () -> this.takeServerCode(task, files)
      );
   }

   private PartFolderWrite.Saved saveBeforeOverwrite(Task task, List<PartFolderWrite.Incoming> files, Long savedAt) {
      PluginProjectService project = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
      Path backup = PartFolderWrite.backupFolder(project.getProjectFilePath(), task.getKey(), Instant.now());
      PartFolderWrite.Saved saved = PartFolderWrite.saveBeforeOverwrite(files, project.getSourceFilesPath(), backup, savedAt);
      if (saved.failure() != null) {
         this.LOG
            .log(
               Level.WARNING,
               "Files of "
                  + task.getKey()
                  + " are not overwritten: the copy to "
                  + backup
                  + " failed after "
                  + saved.copied().size()
                  + " file(s); the part is NOT marked",
               saved.failure()
            );
      } else if (saved.backup() != null) {
         this.LOG
            .log(
               Level.INFO,
               saved.copied().size() + " file(s) of " + task.getKey() + " differing from the answer are copied to " + backup + " before the overwrite"
            );
      }

      return saved;
   }

   private static void tellOverwritten(Task task, PartFolderWrite.Saved saved) {
      if (saved.backup() != null && saved.unsent()) {
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         PluginNotifications.inform(
            localizer.getString("part.overwritten.title"),
            String.format(localizer.getString("part.overwritten"), HtmlSafeText.escape(task.getTitle()), HtmlSafeText.escape(saved.backup().toString()))
         );
      }
   }

   private void takeServerCode(Task task, List<PartFolderWrite.Incoming> files) {
      this.saveDocumentsBeforeReadingFolder();
      PluginProjectService project = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
      Path backup = PartFolderWrite.backupFolder(project.getProjectFilePath(), task.getKey(), Instant.now());
      Path sources = project.getSourceFilesPath();
      ApplicationManager.getApplication().executeOnPooledThread(() -> this.takeServerCodeInBackground(task, files, sources, backup));
   }

   private void takeServerCodeInBackground(Task task, List<PartFolderWrite.Incoming> files, Path sources, Path backup) {
      PartFolderWrite.Taken taken = PartFolderWrite.takeServerCode(files, sources, backup, written -> VfsLookup.refreshAndFind(written));
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      if (taken.failure() != null) {
         this.LOG
            .log(
               Level.WARNING,
               "Taking the code of the last check of " + task.getKey() + " failed; " + taken.replaced().size() + " file(s) replaced, copies in " + backup,
               taken.failure()
            );
         PluginNotifications.warn(
            localizer.getString("part.stale.title"),
            taken.backup() == null
               ? String.format(localizer.getString("part.stale.failed.none"), HtmlSafeText.escape(task.getTitle()))
               : String.format(localizer.getString("part.stale.failed"), HtmlSafeText.escape(task.getTitle()), HtmlSafeText.escape(backup.toString()))
         );
      } else if (!taken.replaced().isEmpty()) {
         this.LOG
            .log(
               Level.INFO,
               "The code of the last check of "
                  + task.getKey()
                  + " is taken: "
                  + taken.replaced().size()
                  + " file(s) replaced, the previous ones copied to "
                  + backup
            );
         PluginNotifications.inform(
            localizer.getString("part.stale.taken.title"),
            String.format(localizer.getString("part.stale.taken"), HtmlSafeText.escape(task.getTitle()), HtmlSafeText.escape(backup.toString()))
         );
      } else {
         this.LOG.log(Level.INFO, "The code of the last check of " + task.getKey() + ": the folder already holds it, nothing replaced");
      }
   }

   public boolean isCurrentTaskShown() {
      return this.currentTaskShown;
   }

   public class CloseFilesAndOpenCurrentTaskProcess implements Runnable {
      private final Task task;

      public CloseFilesAndOpenCurrentTaskProcess(Task task) {
         this.task = task;
      }

      @Override
      public void run() {
         TaskDispatcher.this.taskFilesService.getTaskFilesRootVirtualFile(this.task);
         TaskDispatcher.this.taskFilesService.rememberBinaryEntryCandidates(this.task);
         List<VirtualFile> toOpen = TaskDispatcher.this.taskFilesService.filesToOpenOnSelect(this.task);
         ApplicationManager.getApplication().invokeLater(() -> {
            if (((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().isCloseFilesOnTaskChange()) {
               for (VirtualFile openFile : FileEditorManager.getInstance(TaskDispatcher.this.registry.getCurrentProject()).getOpenFiles()) {
                  FileEditorManager.getInstance(TaskDispatcher.this.registry.getCurrentProject()).closeFile(openFile);
               }
            }

            for (int i = toOpen.size() - 1; i >= 0; i--) {
               FileEditorManager.getInstance(TaskDispatcher.this.registry.getCurrentProject()).openFile(toOpen.get(i), i == 0);
            }
         }, PluginUnload.EXPIRED);
         TaskOpenedHook.run(
            TaskDispatcher.this.taskFilesService == null ? null : TaskDispatcher.this.taskFilesService::taskFilesReady, this.task, TaskDispatcher.this.LOG
         );
         TaskGitRootsSync.taskOnDisk(TaskDispatcher.this.registry.getCurrentProject(), this.task.getKey(), TaskDispatcher.this.LOG);
         TaskDispatcher.this.taskFilesOnDiskListeners.forEach(listener -> listener.filesOnDisk(this.task));
      }
   }

   private class DownloadTaskFilesCallback implements BiConsumer<FilesAnswer, Throwable> {
      private final Task task;

      public DownloadTaskFilesCallback(Task task) {
         this.task = task;
      }

      public void accept(FilesAnswer answer, Throwable throwable) {
         if (!Objects.nonNull(throwable) && !(answer instanceof FilesAnswer.V1)) {
            if (!(answer instanceof FilesAnswer.V2 v2)) {
               TaskDispatcher.this.LOG.log(Level.WARNING, "Task files for " + this.task.getKey() + " were not laid out: " + FilesAnswer.describe(answer));
               TaskDispatcher.this.warnFilesFailed(this.task);
            } else {
               BigTasksService bigTasksService = (BigTasksService)ApplicationManager.getApplication().getService(BigTasksService.class);
               if (bigTasksService.isBigTask(this.task) && bigTasksService.shouldOverride(this.task)) {
                  this.acceptHardV2(v2.answer());
               } else {
                  this.acceptV2(v2.answer());
               }
            }
         } else {
            this.acceptV1(answer instanceof FilesAnswer.V1 v1 ? v1.template() : null, throwable);
         }
      }

      private void acceptV2(TaskFilesV2 answer) {
         FileProtocolProject.markV2(TaskDispatcher.this.LOG);
         TaskFolder folder = TaskDispatcher.this.taskFilesService.taskFolder(this.task);
         if (folder == TaskFolder.FILES) {
            TaskDispatcher.this.LOG
               .log(Level.INFO, "v2 files of " + this.task.getKey() + " are not laid out: the folder already has files, shown from the disk");
            TaskDispatcher.this.afterFilesOnDisk(this.task);
         } else if (folder == TaskFolder.UNKNOWN) {
            TaskDispatcher.this.LOG.log(Level.INFO, "v2 files of " + this.task.getKey() + " are not laid out: the task folder cannot be read");
            TaskDispatcher.this.warnFilesFailed(this.task);
         } else {
            long generation = LinkDownload.generation(TaskDispatcher.this.taskFilesService.getTaskFilesRootPath(this.task));
            V2Layout.Outcome outcome = TaskDispatcher.this.taskFilesService.saveFilesOnDiskV2(answer, this.task);
            TaskDispatcher.this.LOG.log(Level.INFO, "v2 files of " + this.task.getKey() + ": " + outcome.describe());
            TaskDispatcher.this.warnLayout(this.task, outcome);
            if (outcome.laidOut()) {
               LayoutMemory.laidOut(
                  TaskDispatcher.this.taskFilesService.getTaskFilesRootPath(this.task),
                  outcome.links().stream().map(LinkDownload.Link::target).toList(),
                  outcome.resources()
               );
               TaskDispatcher.this.afterFilesOnDisk(this.task);
               TaskDispatcher.this.fetchLinks(this.task, outcome.links(), generation);
            }
         }
      }

      private void acceptHardV2(TaskFilesV2 answer) {
         FileProtocolProject.markV2(TaskDispatcher.this.LOG);
         Path root = TaskDispatcher.this.taskFilesService.getTaskFilesRootPath(this.task);
         long generation = LinkDownload.generation(root);
         V2Layout.Plan plan = TaskDispatcher.this.taskFilesService.planV2(answer, this.task);
         Long savedAt = PartFolderWrite.savedAtMillis(answer.updatedTime);
         if (plan.leaves()) {
            V2Layout.Outcome refused = plan.refused(TaskDispatcher.this.LOG);
            TaskDispatcher.this.LOG.log(Level.INFO, "v2 files of " + this.task.getKey() + " (override): " + refused.describe() + "; the part is NOT marked");
            TaskDispatcher.this.warnLayout(this.task, refused);
         } else {
            List<LinkDownload.Link> links = PartWriteV2.linksToWrite(plan);
            if (links.isEmpty()) {
               this.finishHardV2(plan, Map.of(), generation, savedAt);
            } else {
               Project project = TaskDispatcher.this.registry.getCurrentProject();
               if (project == null) {
                  TaskDispatcher.this.LOG
                     .log(
                        Level.INFO,
                        "v2 files of "
                           + this.task.getKey()
                           + " (override) are not written: no project to fetch "
                           + links.size()
                           + " link(s); the part is NOT marked"
                     );
               } else {
                  String title = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class))
                     .getString("file.protocol.links.progress");
                  boolean hadFiles = TaskDispatcher.this.taskFilesService.taskFolder(this.task) == TaskFolder.FILES;
                  LinkFetch.stage(
                     project,
                     title,
                     links,
                     root,
                     generation,
                     staged -> {
                        List<String> notStaged = staged.stream().filter(one -> !one.ready()).map(one -> one.link().shown()).toList();
                        if (LinkDownload.generation(root) == generation && (!hadFiles || Files.isDirectory(root)) && !project.isDisposed()) {
                           Task now = TaskDispatcher.this.peekCurrentTask();
                           if (now == null || !this.task.getKey().equals(now.getKey())) {
                              TaskDispatcher.this.LOG
                                 .log(
                                    Level.INFO,
                                    "v2 files of " + this.task.getKey() + " (override) are not written: another task is open now; the part is NOT marked"
                                 );
                           } else if (!notStaged.isEmpty() && hadFiles) {
                              TaskDispatcher.this.LOG
                                 .log(
                                    Level.INFO,
                                    "v2 files of "
                                       + this.task.getKey()
                                       + " (override) are not written: "
                                       + notStaged.size()
                                       + " of "
                                       + staged.size()
                                       + " link(s) not fetched "
                                       + notStaged
                                       + "; the part is NOT marked"
                                 );
                              TaskDispatcher.this.warnLinks(this.task, notStaged);
                              TaskDispatcher.this.afterFilesOnDisk(this.task);
                           } else {
                              Map<Path, Path> parts = new HashMap<>();
                              staged.stream().filter(LinkDownload.Staged::ready).forEach(one -> parts.put(one.link().target(), one.part()));
                              this.finishHardV2(plan, parts, generation, savedAt);
                           }
                        } else {
                           TaskDispatcher.this.LOG
                              .log(
                                 Level.INFO,
                                 "v2 files of "
                                    + this.task.getKey()
                                    + " (override) are not written: the folder was reset or the project closed while downloading"
                              );
                        }
                     },
                     TaskDispatcher.this.LOG
                  );
               }
            }
         }
      }

      private void finishHardV2(V2Layout.Plan plan, Map<Path, Path> staged, long generation, Long savedAt) {
         PartFolderWrite.Saved saved = TaskDispatcher.this.saveBeforeOverwrite(this.task, PartWriteV2.overwritten(plan, TaskDispatcher.this.LOG), savedAt);
         if (saved.failure() != null) {
            TaskDispatcher.this.warnFilesFailed(this.task);
            TaskDispatcher.this.afterFilesOnDisk(this.task);
         } else {
            PartWriteV2.Outcome outcome = TaskDispatcher.this.taskFilesService.saveFilesOnDiskHardV2(plan, staged, this.task);
            TaskDispatcher.this.warnLayout(this.task, outcome.asLayout());
            if (outcome.overridden()) {
               ((BigTasksService)ApplicationManager.getApplication().getService(BigTasksService.class)).notifyBigTaskDownloaded(this.task);
               TaskDispatcher.tellOverwritten(this.task, saved);
            } else {
               TaskDispatcher.this.LOG.log(Level.WARNING, "Files of " + this.task.getKey() + " were not all written; the part is NOT marked as downloaded");
               if (outcome.failure() != null) {
                  TaskDispatcher.this.warnFilesFailed(this.task);
               }

               if (!outcome.written().isEmpty()) {
                  TaskDispatcher.tellOverwritten(this.task, saved);
               }
            }

            LayoutMemory.laidOut(TaskDispatcher.this.taskFilesService.getTaskFilesRootPath(this.task), outcome.linkTargets(), outcome.resources());
            TaskDispatcher.this.offerHeld(this.task, outcome, generation);
            TaskDispatcher.this.afterFilesOnDisk(this.task);
         }
      }

      private void acceptV1(TaskTemplateInfo taskTemplateInfo, Throwable throwable) {
         if (Objects.nonNull(throwable)) {
            TaskDispatcher.this.LOG.log(Level.SEVERE, "Error while downloading task files for task " + this.task.getKey(), throwable);
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            PluginNotifications.warn(
               localizer.getString("task.files.failed.title"),
               String.format(localizer.getString("task.files.failed"), HtmlSafeText.escape(this.task.getTitle()))
            );
         } else if (!TaskTemplate.hasFiles(taskTemplateInfo)) {
            TaskDispatcher.this.LOG
               .log(
                  Level.WARNING,
                  "Task files for " + this.task.getKey() + " arrived without a single file: the answer is 200 but empty, the session may be dead"
               );
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            PluginNotifications.warn(
               localizer.getString("task.files.failed.title"),
               String.format(localizer.getString("task.files.failed"), HtmlSafeText.escape(this.task.getTitle()))
            );
         } else {
            TaskDispatcher.this.LOG.log(Level.INFO, String.format("Task file for task %s downloaded.", this.task.getKey()));
            BigTasksService bigTasksService = (BigTasksService)ApplicationManager.getApplication().getService(BigTasksService.class);
            if (bigTasksService.isBigTask(this.task) && bigTasksService.shouldOverride(this.task)) {
               PartFolderWrite.Saved saved = TaskDispatcher.this.saveBeforeOverwrite(
                  this.task,
                  TaskDispatcher.this.taskFilesService.incomingFiles(taskTemplateInfo, this.task),
                  PartFolderWrite.savedAtMillis(taskTemplateInfo.updatedTime)
               );
               if (saved.failure() == null && TaskDispatcher.this.taskFilesService.saveFilesOnDiskHard(taskTemplateInfo, this.task, true)) {
                  bigTasksService.notifyBigTaskDownloaded(this.task);
                  TaskDispatcher.tellOverwritten(this.task, saved);
               } else {
                  TaskDispatcher.this.LOG.log(Level.WARNING, "Files of " + this.task.getKey() + " were not written; the part is NOT marked as downloaded");
                  LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
                  PluginNotifications.warn(
                     localizer.getString("task.files.failed.title"),
                     String.format(localizer.getString("task.files.failed"), HtmlSafeText.escape(this.task.getTitle()))
                  );
                  if (saved.failure() == null) {
                     TaskDispatcher.tellOverwritten(this.task, saved);
                  }
               }
            } else {
               TaskDispatcher.this.taskFilesService.saveFilesOnDisk(taskTemplateInfo, this.task, true);
            }

            TaskDispatcher.this.afterFilesOnDisk(this.task);
         }
      }
   }

   private class PartFilesCallback implements BiConsumer<FilesAnswer, Throwable> {
      private final Task task;
      private final PartsByStatus.Decision decision;

      PartFilesCallback(Task task, PartsByStatus.Decision decision) {
         this.task = task;
         this.decision = decision;
      }

      public void accept(FilesAnswer answer, Throwable throwable) {
         if (!Objects.nonNull(throwable) && !(answer instanceof FilesAnswer.V1)) {
            if (answer instanceof FilesAnswer.V2 v2) {
               this.acceptV2(v2.answer());
            } else {
               TaskDispatcher.this.LOG
                  .log(Level.WARNING, "Task files of " + this.decision.requestKey() + " were not laid out: " + FilesAnswer.describe(answer));
               TaskDispatcher.this.warnFilesFailed(this.task);
            }
         } else {
            this.acceptV1(answer instanceof FilesAnswer.V1 v1 ? v1.template() : null, throwable);
         }
      }

      private void acceptV2(TaskFilesV2 answer) {
         FileProtocolProject.markV2(TaskDispatcher.this.LOG);
         Path root = TaskDispatcher.this.taskFilesService.getTaskFilesRootPath(this.task);
         long generation = LinkDownload.generation(root);
         PartWriteV2.Outcome outcome = TaskDispatcher.this.taskFilesService.saveMissingFilesOnDiskV2(answer, this.task);
         TaskDispatcher.this.warnLayout(this.task, outcome.asLayout());
         if (outcome.complete()) {
            ((BigTasksService)ApplicationManager.getApplication().getService(BigTasksService.class)).markPart(this.decision.requestKey());
         } else {
            TaskDispatcher.this.LOG.log(Level.WARNING, "Files of " + this.decision.requestKey() + " were not all written; the part is NOT marked");
            if (outcome.failure() != null) {
               TaskDispatcher.this.warnFilesFailed(this.task);
            }
         }

         if (outcome.laidOut()) {
            LayoutMemory.laidOut(root, outcome.linkTargets(), outcome.resources());
         }

         if (PartFolderWrite.offersServerCodeOn(this.decision.kind(), outcome.stale())) {
            TaskDispatcher.this.offerServerCode(this.task, outcome.offer());
         }

         TaskDispatcher.this.offerHeld(this.task, outcome, generation);
         TaskDispatcher.this.afterFilesOnDisk(this.task);
         TaskDispatcher.this.fetchLinks(this.task, outcome.links(), generation);
      }

      private void acceptV1(TaskTemplateInfo taskTemplateInfo, Throwable throwable) {
         if (Objects.nonNull(throwable)) {
            TaskDispatcher.this.LOG
               .log(Level.SEVERE, "Error while downloading task files of " + this.decision.requestKey() + " for " + this.task.getKey(), throwable);
            TaskDispatcher.this.warnFilesFailed(this.task);
         } else if (!TaskTemplate.hasFiles(taskTemplateInfo)) {
            TaskDispatcher.this.LOG.log(Level.WARNING, "Task files of " + this.decision.requestKey() + " arrived without a single file");
            TaskDispatcher.this.warnFilesFailed(this.task);
         } else {
            PartFolderWrite.Outcome outcome = TaskDispatcher.this.taskFilesService.saveMissingFilesOnDisk(taskTemplateInfo, this.task);
            if (outcome.complete()) {
               ((BigTasksService)ApplicationManager.getApplication().getService(BigTasksService.class)).markPart(this.decision.requestKey());
            } else {
               TaskDispatcher.this.LOG.log(Level.WARNING, "Files of " + this.decision.requestKey() + " were not all written; the part is NOT marked");
               TaskDispatcher.this.warnFilesFailed(this.task);
            }

            if (PartFolderWrite.offersServerCode(this.decision.kind(), outcome)) {
               TaskDispatcher.this.offerServerCode(this.task, TaskDispatcher.this.taskFilesService.incomingFiles(taskTemplateInfo, this.task));
            }

            TaskDispatcher.this.afterFilesOnDisk(this.task);
         }
      }
   }

   public interface TaskDeselectedListener {
      void taskDeselected(Task var1);
   }

   public interface TaskFilesOnDiskListener {
      void filesOnDisk(Task var1);
   }

   public interface TaskSelectedListener {
      void taskSelected(Task var1);
   }

   public interface TaskStatusListener {
      void statusChanged(Task var1, TaskStatus var2);
   }
}
