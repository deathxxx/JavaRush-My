package com.homework.plugin.task;

import java.util.OptionalInt;
import java.util.Set;

public final class LevelNumbering {
   static final int COVERAGE_NUMERATOR = 3;
   static final int COVERAGE_DENOMINATOR = 4;

   private LevelNumbering() {
   }

   public static boolean keyAgreesWithLevel(String taskKey, Integer levelIdentifier) {
      if (taskKey != null && levelIdentifier != null) {
         OptionalInt fromKey = TaskKey.levelOf(taskKey);
         return fromKey.isEmpty() || fromKey.getAsInt() == levelIdentifier;
      } else {
         return true;
      }
   }

   public static boolean indexLooksLikeSkeleton(Set<Integer> keyLevels, Set<Integer> skeletonLevels) {
      if (keyLevels == null || skeletonLevels == null || keyLevels.isEmpty() || skeletonLevels.isEmpty()) {
         return false;
      } else {
         return !skeletonLevels.containsAll(keyLevels) ? false : keyLevels.size() * 4 >= skeletonLevels.size() * 3;
      }
   }
}
