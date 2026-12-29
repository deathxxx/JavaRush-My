package com.homework.plugin.task;

import java.util.Collection;

public final class TaskToOpen {
   private TaskToOpen() {
   }

   public static String decide(String sharedKey, String ourKey, Collection<String> knownKeys) {
      if (isUsable(sharedKey, knownKeys)) {
         return sharedKey.strip();
      } else {
         return isUsable(ourKey, knownKeys) ? ourKey.strip() : null;
      }
   }

   public static String decideWithoutTree(String sharedKey, String ourKey) {
      if (sharedKey != null && !sharedKey.isBlank()) {
         return sharedKey.strip();
      } else {
         return ourKey != null && !ourKey.isBlank() ? ourKey.strip() : null;
      }
   }

   private static boolean isUsable(String key, Collection<String> knownKeys) {
      return key != null && !key.isBlank() ? knownKeys != null && knownKeys.contains(key.strip()) : false;
   }
}
