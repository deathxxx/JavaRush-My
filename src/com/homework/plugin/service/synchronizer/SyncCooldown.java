package com.homework.plugin.service.synchronizer;

public final class SyncCooldown {
   private SyncCooldown() {
   }

   public static boolean expired(long now, long lastRun, long gap) {
      return now < lastRun ? true : now - lastRun >= gap;
   }

   public static long releaseIfMine(long currentMark, long myMark) {
      return currentMark == myMark ? 0L : currentMark;
   }

   public static long remainingMillis(long now, long lastRun, long gap) {
      return expired(now, lastRun, gap) ? 0L : gap - (now - lastRun);
   }

   public static long remainingSeconds(long now, long lastRun, long gap) {
      long millis = remainingMillis(now, lastRun, gap);
      return millis <= 0L ? 0L : Math.max(1L, (millis + 999L) / 1000L);
   }
}
