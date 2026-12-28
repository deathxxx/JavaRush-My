package com.homework.plugin.log;

import java.util.logging.Level;

public final class LogSendingPolicy {
   static final int FAILURES_BEFORE_PAUSE = 3;
   static final long FIRST_PAUSE_MILLIS = 60000L;
   static final long MAX_PAUSE_MILLIS = 1800000L;

   private LogSendingPolicy() {
   }

   public static boolean isSentToServer(Level level) {
      return level != null && level.intValue() >= Level.WARNING.intValue();
   }

   public static boolean shouldStopSending(int statusCode) {
      return statusCode == 429 ? false : statusCode >= 400 && statusCode < 500;
   }

   public static boolean isSuccess(int statusCode) {
      return statusCode >= 200 && statusCode < 300;
   }

   public static long pauseAfter(int failuresInRow) {
      if (failuresInRow < 3) {
         return 0L;
      }

      int doublings = Math.min(failuresInRow - 3, 30);
      long pause = 60000L << doublings;
      return pause > 0L && pause <= 1800000L ? pause : 1800000L;
   }
}
