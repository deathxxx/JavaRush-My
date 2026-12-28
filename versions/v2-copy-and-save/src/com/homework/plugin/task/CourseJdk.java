package com.homework.plugin.task;

import java.util.List;

public final class CourseJdk {
   public static final String PROPERTY = "javarush.plugin.jdk-by-course";
   public static final List<String> WITHOUT_JAVA = TaskProfiles.coursesWithoutJdk(TaskProfileRows.TABLE);

   private CourseJdk() {
   }

   public static boolean enabled(String rawValue) {
      return rawValue == null || !"false".equalsIgnoreCase(rawValue.trim());
   }

   public static boolean needed(String course) {
      return needed(course, System.getProperty("javarush.plugin.jdk-by-course"));
   }

   public static boolean needed(String course, String rawSwitch) {
      return TaskProfiles.forCourse(TaskProfileRows.TABLE, course, TaskProfiles.Switches.of(null, rawSwitch)).environment() == TaskProfile.Environment.JDK;
   }

   public static boolean enabled() {
      return enabled(System.getProperty("javarush.plugin.jdk-by-course"));
   }

   public static String describe(String course) {
      return describe(course, System.getProperty("javarush.plugin.jdk-by-course"));
   }

   public static String describe(String course, String rawSwitch) {
      return "JDK rule: course "
         + course
         + " -> "
         + (needed(course, rawSwitch) ? "JDK" : "no JDK")
         + (enabled(rawSwitch) ? "" : " (switched off: -Djavarush.plugin.jdk-by-course=false)");
   }

   public static CourseJdk.Notice notice(boolean switchOn, boolean jdkNeeded, boolean skippedByCourse, boolean projectHasSdk, boolean installing) {
      if (!switchOn) {
         return CourseJdk.Notice.NONE;
      } else if (!jdkNeeded) {
         return CourseJdk.Notice.WITHOUT_JDK;
      } else if (!skippedByCourse) {
         return CourseJdk.Notice.NONE;
      } else if (projectHasSdk) {
         return CourseJdk.Notice.FORGET_SKIP;
      } else {
         return installing ? CourseJdk.Notice.NONE : CourseJdk.Notice.OFFER;
      }
   }

   public enum Notice {
      NONE,
      WITHOUT_JDK,
      OFFER,
      FORGET_SKIP;
   }
}
