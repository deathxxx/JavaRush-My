package com.homework.plugin.task;

public final class LazyTreeMode {
   public static final String PROPERTY = "javarush.plugin.lazy-tree";

   private LazyTreeMode() {
   }

   public static boolean isEnabled() {
      return isEnabled(System.getProperty("javarush.plugin.lazy-tree"));
   }

   public static boolean isEnabled(String rawValue) {
      return rawValue == null || !"false".equalsIgnoreCase(rawValue.trim());
   }
}
