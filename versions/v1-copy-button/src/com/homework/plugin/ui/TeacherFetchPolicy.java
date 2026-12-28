package com.homework.plugin.ui;

public final class TeacherFetchPolicy {
   public static final long RETRY_AFTER_FAILURE_MILLIS = 60000L;

   private TeacherFetchPolicy() {
   }

   public static boolean shouldFetch(TeacherFetchPolicy.Outcome lastOutcome, long lastAttemptAt, long now) {
      if (lastOutcome == null) {
         return true;
      }

      return switch (lastOutcome) {
         case LOADED -> false;
         case ABSENT -> false;
         case FAILED -> elapsed(lastAttemptAt, now) >= 60000L;
      };
   }

   private static long elapsed(long lastAttemptAt, long now) {
      long difference = now - lastAttemptAt;
      return difference < 0L ? Long.MAX_VALUE : difference;
   }

   public enum Outcome {
      LOADED,
      ABSENT,
      FAILED;
   }
}
