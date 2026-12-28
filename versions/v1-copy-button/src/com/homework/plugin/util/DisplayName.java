package com.homework.plugin.util;

public final class DisplayName {
   public static final String FALLBACK = "User";
   public static final String ELLIPSIS = "…";

   private DisplayName() {
   }

   public static String orFallback(String displayName) {
      return isBlank(displayName) ? "User" : displayName.trim();
   }

   public static String shortened(String displayName, int maxLength) {
      String name = orFallback(displayName);
      if (maxLength <= 0 || name.length() <= maxLength) {
         return name;
      } else {
         return maxLength == 1 ? name.substring(0, 1) : name.substring(0, maxLength - 1) + "…";
      }
   }

   private static boolean isBlank(String value) {
      return value == null || value.trim().isEmpty();
   }
}
