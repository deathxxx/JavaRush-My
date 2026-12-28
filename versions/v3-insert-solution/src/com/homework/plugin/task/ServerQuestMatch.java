package com.homework.plugin.task;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class ServerQuestMatch {
   private ServerQuestMatch() {
   }

   public static String identityOf(Quest quest, TaskTree taskTree, CourseStatusIndex index) {
      if (quest != null && index != null && !index.isEmpty() && quest.getIdentifier() != Quest.QuestIdentifier.QUEST_GAMES) {
         if (!isCourse2026Quest(quest)) {
            return null;
         }

         Set<String> own = evidenceOf(quest, index);
         if (own.size() != 1) {
            return null;
         }

         String identity = own.iterator().next();

         for (Quest other : TreeNodeVisibility.questsOf(taskTree)) {
            if (other != null && other != quest && evidenceOf(other, index).contains(identity)) {
               return null;
            }
         }

         for (Level level : TreeNodeVisibility.levelsOf(quest)) {
            if (level != null && level.getIdentifier() != null && TreeNodeVisibility.tasksLoaded(level)) {
               Set<String> keys = new HashSet<>();

               for (Task task : TreeNodeVisibility.tasksOf(level)) {
                  if (task != null && task.getKey() != null) {
                     keys.add(task.getKey().toLowerCase(Locale.ROOT));
                  }
               }

               if (!keys.containsAll(index.keysOnLevel(identity, level.getIdentifier()))) {
                  return null;
               }
            }
         }

         return identity;
      } else {
         return null;
      }
   }

   static boolean isCourse2026Quest(Quest quest) {
      boolean any = false;

      for (Level level : TreeNodeVisibility.levelsOf(quest)) {
         for (Task task : TreeNodeVisibility.tasksOf(level)) {
            if (task != null && task.getKey() != null) {
               if (!TaskKey.isCourse2026(task.getKey())) {
                  return false;
               }

               any = true;
            }
         }
      }

      return any;
   }

   private static Set<String> evidenceOf(Quest quest, CourseStatusIndex index) {
      Set<String> found = new HashSet<>();

      for (Level level : TreeNodeVisibility.levelsOf(quest)) {
         for (Task task : TreeNodeVisibility.tasksOf(level)) {
            if (task != null && task.getKey() != null) {
               String identity = index.serverIdentityOf(task.getKey());
               if (identity != null) {
                  found.add(identity);
               }
            }
         }
      }

      return found;
   }
}
