package com.homework.plugin.service;

public final class LoginDecision {
   public static final long RELOGIN_COOLDOWN_MILLIS = 300000L;

   private LoginDecision() {
   }

   public static boolean isLoggedIn(String ourSecretKey) {
      return notBlank(ourSecretKey);
   }

   public static boolean shouldLoginAutomatically(String keyFromFile, boolean alreadyLoggedIn) {
      return alreadyLoggedIn ? false : notBlank(keyFromFile);
   }

   public static boolean shouldPublishOurKey(String keyFromFile, String ourSecretKey) {
      return isLoggedIn(ourSecretKey) && !notBlank(keyFromFile);
   }

   public static boolean shouldReloginAfterDeadSession(String secretKey, long lastAttemptMillis, long nowMillis, long cooldownMillis) {
      if (!notBlank(secretKey)) {
         return false;
      } else {
         return lastAttemptMillis <= 0L ? true : nowMillis - lastAttemptMillis >= cooldownMillis;
      }
   }

   public static boolean isAnotherStudent(String previousKey, String newKey) {
      return notBlank(previousKey) && notBlank(newKey) ? !previousKey.trim().equals(newKey.trim()) : false;
   }

   private static boolean notBlank(String value) {
      return value != null && !value.trim().isEmpty();
   }
}
