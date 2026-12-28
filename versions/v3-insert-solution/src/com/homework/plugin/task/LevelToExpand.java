package com.homework.plugin.task;

import java.util.List;

public final class LevelToExpand {
   private LevelToExpand() {
   }

   public static boolean canJudge(String questPrefix, CourseStatusIndex index) {
      return questPrefix != null && index != null && !index.isEmpty() && !index.looksTruncated();
   }

   public static Integer choose(List<Integer> levels, String questPrefix, CourseStatusIndex index) {
      if (levels != null && !levels.isEmpty()) {
         Integer first = null;

         for (Integer level : levels) {
            if (level != null) {
               first = level;
               break;
            }
         }

         if (first == null) {
            return null;
         }

         if (!canJudge(questPrefix, index)) {
            return first;
         }

         for (Integer level : levels) {
            if (level != null && !index.isLevelFullySolved(questPrefix, level)) {
               return level;
            }
         }

         return first;
      } else {
         return null;
      }
   }
}
