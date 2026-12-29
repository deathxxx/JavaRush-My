package com.homework.plugin.task;

import java.util.Set;

public final class CourseSearchScope {
   private CourseSearchScope() {
   }

   public static CourseSearchScope.Reach reachOf(boolean lazyMode, CourseStatusIndex index) {
      if (!lazyMode) {
         return CourseSearchScope.Reach.WHOLE_COURSE;
      } else if (index != null && !index.isEmpty()) {
         return index.knowsTitles() ? CourseSearchScope.Reach.WHOLE_COURSE : CourseSearchScope.Reach.KEYS_AND_LOADED;
      } else {
         return CourseSearchScope.Reach.LOADED_ONLY;
      }
   }

   public static boolean showUnloadedLevel(String questPrefix, int level, String query, CourseStatusIndex index, Set<Integer> matchingLevels) {
      if (query == null || query.isBlank()) {
         return true;
      } else if (index == null || index.isEmpty()) {
         return true;
      } else if (questPrefix == null) {
         return true;
      } else if (matchingLevels != null && matchingLevels.contains(level)) {
         return true;
      } else {
         return index.looksTruncated() ? true : !index.knowsTitles() || index.totalOnLevel(questPrefix, level) == 0;
      }
   }

   public static boolean shouldWarnAboutReach(CourseSearchScope.Reach reach, String query) {
      return reach != CourseSearchScope.Reach.WHOLE_COURSE && query != null && !query.isBlank();
   }

   public enum Reach {
      WHOLE_COURSE,
      KEYS_AND_LOADED,
      LOADED_ONLY;
   }
}
