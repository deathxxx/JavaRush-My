package com.homework.plugin.task;

public final class CurrentTaskCache {
   private CurrentTaskCache() {
   }

   public static boolean isStale(boolean cachedTaskPresent, String savedTaskKey) {
      return cachedTaskPresent && isBlank(savedTaskKey);
   }

   private static boolean isBlank(String value) {
      return value == null || value.isBlank();
   }
}
