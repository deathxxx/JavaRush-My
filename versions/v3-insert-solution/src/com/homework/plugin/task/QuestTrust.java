package com.homework.plugin.task;

import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class QuestTrust {
   private QuestTrust() {
   }

   public static boolean trusts(Quest quest, String prefix, TaskTree taskTree, CourseStatusIndex index) {
      if (prefix == null) {
         return false;
      }

      boolean allLoaded = true;

      for (Level level : TreeNodeVisibility.levelsOf(quest)) {
         if (level != null && level.getIdentifier() != null) {
            if (!TreeNodeVisibility.tasksLoaded(level)) {
               allLoaded = false;
            } else {
               Set<String> keys = new HashSet<>();

               for (Task task : TreeNodeVisibility.tasksOf(level)) {
                  if (task != null && task.getKey() != null) {
                     Optional<String> own = TaskKey.questPrefixOf(task.getKey());
                     if (own.isPresent() && !own.get().equals(prefix)) {
                        return false;
                     }

                     keys.add(task.getKey().toLowerCase(Locale.ROOT));
                  }
               }

               if (index != null && !keys.containsAll(index.keysOnLevel(prefix, level.getIdentifier()))) {
                  return false;
               }
            }
         }
      }

      return !allLoaded && hasOrphanPrefix(taskTree, index) ? index != null && index.levelsKnown(prefix).equals(skeletonOf(quest)) : true;
   }

   private static Set<Integer> skeletonOf(Quest quest) {
      Set<Integer> skeleton = new HashSet<>();

      for (Level level : TreeNodeVisibility.levelsOf(quest)) {
         if (level != null && level.getIdentifier() != null) {
            skeleton.add(level.getIdentifier());
         }
      }

      return skeleton;
   }

   static boolean hasOrphanPrefix(TaskTree taskTree, CourseStatusIndex index) {
      if (index == null) {
         return false;
      }

      for (String prefix : index.questPrefixes()) {
         Set<Integer> known = index.levelsKnown(prefix);
         boolean fits = false;

         for (Quest quest : TreeNodeVisibility.questsOf(taskTree)) {
            if (skeletonOf(quest).containsAll(known)) {
               fits = true;
               break;
            }
         }

         if (!fits) {
            return true;
         }
      }

      return false;
   }
}
