package com.homework.plugin.task;

import com.homework.plugin.client.dto.TaskInfo;
import java.util.ArrayList;
import java.util.List;

public final class LevelPageMerge {
   private LevelPageMerge() {
   }

   public static boolean merge(TaskTree tree, Quest.QuestIdentifier questKey, Integer levelNumber, List<TaskInfo> page) {
      return merge(tree, questKey == null ? null : questKey.name(), levelNumber, page);
   }

   public static boolean merge(TaskTree tree, String questKey, Integer levelNumber, List<TaskInfo> page) {
      if (tree != null && questKey != null && levelNumber != null && page != null) {
         Level target = findLevel(tree, questKey, levelNumber);
         if (target == null) {
            return false;
         }

         List<Task> tasks = new ArrayList<>();

         for (TaskInfo info : page) {
            if (info != null && info.key != null) {
               tasks.add(TaskTree.taskInfoToTask(info));
            }
         }

         target.setTasks(tasks);
         tree.forgetIndex();
         return true;
      } else {
         return false;
      }
   }

   private static Level findLevel(TaskTree tree, String questKey, int levelNumber) {
      for (Quest quest : TreeNodeVisibility.questsOf(tree)) {
         if (quest != null && questKey.equals(quest.questKeyForServer())) {
            for (Level level : TreeNodeVisibility.levelsOf(quest)) {
               if (level != null && level.getIdentifier() != null && level.getIdentifier() == levelNumber) {
                  return level;
               }
            }
         }
      }

      return null;
   }
}
