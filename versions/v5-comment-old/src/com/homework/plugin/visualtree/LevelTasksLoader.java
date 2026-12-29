package com.homework.plugin.visualtree;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.FilterService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.task.CourseStatusIndex;
import com.homework.plugin.task.Level;
import com.homework.plugin.task.LevelLoadDecision;
import com.homework.plugin.task.LevelPageMerge;
import com.homework.plugin.task.Quest;
import com.homework.plugin.task.QuestLookup;
import com.homework.plugin.task.TreeNodeVisibility;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;
import javax.swing.tree.DefaultTreeModel;

public final class LevelTasksLoader {
   private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final Project project;
   private final MyTree tree;
   private final Set<String> requested = ConcurrentHashMap.newKeySet();
   private final AtomicLong generation = new AtomicLong();
   private static final int PARALLEL_LEVEL_REQUESTS = 3;
   private final Semaphore inFlight = new Semaphore(3);

   public LevelTasksLoader(Project project, MyTree tree) {
      this.project = project;
      this.tree = tree;
   }

   public void onLevelExpanded(LevelTreeNode levelNode, QuestTreeNode questNode) {
      if (levelNode != null && questNode != null && questNode.getQuest() != null) {
         Level level = levelNode.getTaskLevel();
         Quest.QuestIdentifier questKey = questNode.getQuest().getIdentifier();
         String serverKey = questNode.getQuest().questKeyForServer();
         if (level != null && questKey != null && level.getIdentifier() != null) {
            if (serverKey == null) {
               LOG.log(
                  java.util.logging.Level.WARNING,
                  "Quest "
                     + questKey
                     + " has no server key; its level "
                     + level.getIdentifier()
                     + " cannot be requested. The tree was probably restored from a state saved by an older build"
               );
               this.markLevel(levelNode, LevelNodeLabel.State.FAILED);
            } else {
               String key = LevelLoadDecision.levelKey(serverKey, level.getIdentifier());
               if (LevelLoadDecision.shouldLoad(level, this.requested.contains(key))) {
                  this.requested.add(key);
                  this.markLevel(levelNode, LevelNodeLabel.State.LOADING);
                  long bornAt = this.generation.get();
                  ApplicationManager.getApplication().executeOnPooledThread(() -> {
                     try {
                        this.inFlight.acquire();
                     } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        this.forget(key, bornAt);
                        return;
                     }

                     try {
                        this.loadInBackground(levelNode, questKey, serverKey, level, key, bornAt);
                     } finally {
                        this.inFlight.release();
                     }
                  });
               }
            }
         }
      }
   }

   private void forget(String key, long bornAt) {
      if (this.generation.get() == bornAt) {
         this.requested.remove(key);
      }
   }

   private void loadInBackground(LevelTreeNode levelNode, Quest.QuestIdentifier questKey, String serverKey, Level level, String key, long bornAt) {
      List<TaskInfo> page;
      try {
         page = PluginHttpClient.getInstance().getLevelTasks(serverKey, level.getIdentifier());
      } catch (Throwable failure) {
         this.forget(key, bornAt);
         this.markLevelFromBackground(levelNode, bornAt);
         LOG.log(java.util.logging.Level.WARNING, "Cannot load tasks of " + key, failure);
         return;
      }

      if (page == null) {
         this.forget(key, bornAt);
         this.markLevelFromBackground(levelNode, bornAt);
         LOG.log(java.util.logging.Level.WARNING, "Tasks of " + key + " did not arrive; the level stays unloaded");
      } else {
         List<TaskInfo> arrived = page;
         ApplicationManager.getApplication().invokeLater(() -> this.applyPage(levelNode, questKey, serverKey, level, arrived), PluginUnload.EXPIRED);
      }
   }

   private void applyPage(
      final LevelTreeNode levelNode, final Quest.QuestIdentifier questKey, final String serverKey, final Level level, final List<TaskInfo> page
   ) {
      try {
         final Quest quest = this.questOf(questKey, serverKey);
         final String prefixBefore = this.treePrefixOf(quest);
         if (!LevelPageMerge.merge(this.tree.getTaskTree(), serverKey, level.getIdentifier(), page)) {
            LOG.log(
               java.util.logging.Level.WARNING,
               "Level " + LevelLoadDecision.levelKey(serverKey, level.getIdentifier()) + " is no longer in the tree; the page is dropped"
            );
            this.markLevel(levelNode, LevelNodeLabel.State.NONE);
            return;
         }

         if (levelNode.getRoot() != this.tree.getModel().getRoot()) {
            LOG.log(
               java.util.logging.Level.INFO,
               "Level "
                  + LevelLoadDecision.levelKey(serverKey, level.getIdentifier())
                  + " arrived after the tree was rebuilt: "
                  + page.size()
                  + " task(s) merged, refreshing instead of attaching"
            );
            this.markLevel(levelNode, LevelNodeLabel.State.NONE);
            this.tree.refreshRoot();
            return;
         }

         final FilterService filterService = (FilterService)ApplicationManager.getApplication().getService(FilterService.class);
         PageFinish.run(
            new PageFinish.Steps() {
               private String prefixAfter;

               @Override
               public int fill() {
                  return LevelFill.fill(
                     levelNode,
                     TreeNodeVisibility.tasksOf(level),
                     filterService::isTaskSuitFilter,
                     task -> new TaskTreeNode(LevelTasksLoader.this.project, task, LevelTasksLoader.this.tree::cardFor)
                  );
               }

               @Override
               public void labelLoaded() {
                  LevelTasksLoader.this.markLevel(levelNode, LevelNodeLabel.State.NONE);
                  ((DefaultTreeModel)LevelTasksLoader.this.tree.getModel()).nodeStructureChanged(levelNode);
               }

               @Override
               public void logLoaded() {
                  LevelTasksLoader.LOG
                     .log(
                        java.util.logging.Level.INFO,
                        "Level " + LevelLoadDecision.levelKey(serverKey, level.getIdentifier()) + " loaded: " + page.size() + " task(s)"
                     );
               }

               @Override
               public EmptyLevelPrune.Result prune() {
                  return EmptyLevelPrune.apply((DefaultTreeModel)LevelTasksLoader.this.tree.getModel(), levelNode);
               }

               @Override
               public boolean questVerdictChanged() {
                  this.prefixAfter = LevelTasksLoader.this.treePrefixOf(quest);
                  boolean changed = LevelLoadDecision.shouldRefreshAfterMerge(prefixBefore, this.prefixAfter);
                  if (changed) {
                     LevelTasksLoader.LOG
                        .log(
                           java.util.logging.Level.INFO,
                           "Quest "
                              + questKey
                              + (this.prefixAfter != null ? " became known by task keys" : " is no longer trusted: task keys lie about the level")
                              + "; refreshing the tree"
                        );
                  }

                  return changed;
               }

               @Override
               public void refreshTree() {
                  LevelTasksLoader.this.tree.refreshRoot();
               }

               @Override
               public void reconsiderAutoExpansion() {
                  LevelTasksLoader.this.tree.reconsiderAutoExpansion();
               }

               @Override
               public void logHidden(int arrived) {
                  LevelTasksLoader.LOG
                     .log(
                        java.util.logging.Level.INFO,
                        "Level " + LevelLoadDecision.levelKey(serverKey, level.getIdentifier()) + ": " + arrived + " task(s), none shown; the level is hidden"
                     );
               }
            }
         );
      } catch (Throwable failure) {
         LOG.log(java.util.logging.Level.WARNING, "Cannot show tasks of " + LevelLoadDecision.levelKey(serverKey, level.getIdentifier()), failure);
         this.markLevel(levelNode, LevelNodeLabel.State.FAILED);
      }
   }

   private void markLevel(LevelTreeNode levelNode, LevelNodeLabel.State state) {
      if (levelNode != null) {
         try {
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            String key = LevelNodeLabel.textKey(state);
            levelNode.setLoadState(state, key == null ? null : localizer.getString(key));
            ((DefaultTreeModel)this.tree.getModel()).nodeChanged(levelNode);
         } catch (Throwable failure) {
            LOG.log(java.util.logging.Level.WARNING, "Cannot update the level label", failure);
         }
      }
   }

   private void markLevelFromBackground(LevelTreeNode levelNode, long bornAt) {
      ApplicationManager.getApplication().invokeLater(() -> {
         if (this.generation.get() == bornAt) {
            this.markLevel(levelNode, LevelNodeLabel.State.FAILED);
         }
      }, PluginUnload.EXPIRED);
   }

   private String treePrefixOf(Quest quest) {
      if (quest == null) {
         return null;
      }

      CourseStatusIndex index = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getStatusIndex();
      return TreeNodeVisibility.questPrefixOf(quest, this.tree.getTaskTree(), index);
   }

   private Quest questOf(Quest.QuestIdentifier questKey, String serverKey) {
      return QuestLookup.find(TreeNodeVisibility.questsOf(this.tree.getTaskTree()), serverKey, questKey);
   }

   public int requestedCount() {
      return this.requested.size();
   }

   public void forgetRequested() {
      this.generation.incrementAndGet();
      this.requested.clear();
   }
}
