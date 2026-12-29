package com.homework.plugin.panel;

public final class VerdictRouting {
   private VerdictRouting() {
   }

   public static boolean shouldAnimate(String shownTaskKey, String validatedTaskKey) {
      return validatedTaskKey != null && !validatedTaskKey.isBlank() ? validatedTaskKey.equals(shownTaskKey) : false;
   }

   public static String outcomeBelongsTo(String validatedTaskKey, String shownTaskKey) {
      return validatedTaskKey != null && !validatedTaskKey.isBlank() ? validatedTaskKey : shownTaskKey;
   }
}
