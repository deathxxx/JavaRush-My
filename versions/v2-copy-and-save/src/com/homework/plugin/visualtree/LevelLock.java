package com.homework.plugin.visualtree;

import com.homework.plugin.task.Course2026Modules;
import com.homework.plugin.task.CourseStatusIndex;

final class LevelLock {
   static final String UNAVAILABLE = "UNAVAILABLE";

   private LevelLock() {
   }

   static boolean of(CourseStatusIndex index, String questPrefix, Course2026Modules.Module module, Integer level, boolean course2026, String skeletonStatus) {
      if (questPrefix != null) {
         return index != null && level != null && index.isLevelLocked(questPrefix, level);
      } else {
         return module != null && index != null && !index.looksTruncated()
            ? level != null && index.isLevelLocked(module.serverIdentity(), level)
            : course2026 && "UNAVAILABLE".equals(skeletonStatus);
      }
   }
}
