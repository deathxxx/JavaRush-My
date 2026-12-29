package com.homework.plugin.task;

public final class ShellCourses {
   public static final String PROPERTY = "javarush.plugin.shell-courses";

   private ShellCourses() {
   }

   public static boolean enabled() {
      return enabled(System.getProperty("javarush.plugin.shell-courses"));
   }

   public static boolean enabled(String rawValue) {
      return rawValue == null || !"false".equalsIgnoreCase(rawValue.trim());
   }
}
