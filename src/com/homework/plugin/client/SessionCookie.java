package com.homework.plugin.client;

public final class SessionCookie {
   static final long DELETE_NOW = 0L;

   private SessionCookie() {
   }

   public static boolean isUsable(String value, long maxAge) {
      return maxAge == 0L ? false : value != null && !value.trim().isEmpty();
   }
}
