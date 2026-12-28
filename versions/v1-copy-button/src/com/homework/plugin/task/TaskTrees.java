package com.homework.plugin.task;

import java.util.List;

public final class TaskTrees {
   private TaskTrees() {
   }

   public static boolean isUsable(TaskTree tree) {
      return LazyTreeMode.isEnabled() ? hasLevels(tree) : hasTasks(tree);
   }

   public static boolean isSkeleton(TaskTree tree) {
      if (tree != null && tree.getQuestList() != null) {
         for (Quest quest : tree.getQuestList()) {
            if (quest != null && quest.getLevels() != null) {
               for (Level level : quest.getLevels()) {
                  if (level != null && level.getTasks() == null) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean worthSaving(TaskTree tree) {
      return isUsable(tree) && !isSkeleton(tree);
   }

   public static TaskTrees.SavedTreeAction actionForSaved(TaskTree incoming) {
      if (worthSaving(incoming)) {
         return TaskTrees.SavedTreeAction.SAVE;
      } else {
         return isUsable(incoming) ? TaskTrees.SavedTreeAction.DROP : TaskTrees.SavedTreeAction.KEEP;
      }
   }

   public static boolean savedFits(TaskTree saved, boolean lazyMode) {
      return lazyMode ? isSkeleton(saved) : hasTasks(saved);
   }

   public static boolean fitsPane(TaskTree tree, boolean lazyMode, boolean cameFromServer) {
      boolean usable = lazyMode ? hasLevels(tree) : hasTasks(tree);
      return !usable ? false : cameFromServer || savedFits(tree, lazyMode);
   }

   public static boolean hasLevels(TaskTree tree) {
      if (tree != null && tree.getQuestList() != null) {
         for (Quest quest : tree.getQuestList()) {
            if (quest != null && quest.getLevels() != null && !quest.getLevels().isEmpty()) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean hasTasks(TaskTree tree) {
      if (tree == null) {
         return false;
      }

      List<Quest> quests = tree.getQuestList();
      if (quests == null) {
         return false;
      }

      for (Quest quest : quests) {
         if (quest != null && quest.getLevels() != null) {
            for (Level level : quest.getLevels()) {
               if (level != null && level.getTasks() != null && !level.getTasks().isEmpty()) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public enum SavedTreeAction {
      SAVE,
      DROP,
      KEEP;
   }
}
