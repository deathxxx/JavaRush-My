package com.homework.plugin.service.synchronizer;

public final class BackgroundSyncGate {
   private BackgroundSyncGate() {
   }

   public static boolean allowPeriodic(boolean ideActive, boolean ranAtLeastOnce) {
      return !ranAtLeastOnce ? true : ideActive;
   }

   public static boolean profileIsDueOnActivation(long now, long lastProfileSync, long periodMillis) {
      if (lastProfileSync <= 0L) {
         return true;
      } else {
         return now < lastProfileSync ? true : now - lastProfileSync >= periodMillis;
      }
   }
}
