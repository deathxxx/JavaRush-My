package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class GradleWrapperFiles {
   public static final String VERSION = "9.8.1";
   public static final String JAR_SHA256 = "3b8a25775a69158b5ad2b1d17a80a88dc7b40a352a73eb27d06c612a7ce68e98";
   public static final String DIST_SHA256 = "dce76f55f8e251a3a1f130eb120f30b3d271de2b76c9b0729d316b5a1b6dc01f";
   public static final String GRADLEW = "gradlew";
   public static final String GRADLEW_BAT = "gradlew.bat";
   public static final String JAR = "gradle/wrapper/gradle-wrapper.jar";
   public static final String PROPERTIES = "gradle/wrapper/gradle-wrapper.properties";
   public static final List<String> ENTRIES = List.of("gradlew", "gradlew.bat", "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties");

   private GradleWrapperFiles() {
   }

   public static boolean present(boolean exists, boolean regularFile, long size) {
      return exists && (!regularFile || size > 0L);
   }

   public static List<String> missing(Set<String> present) {
      List<String> missing = new ArrayList<>();

      for (String entry : ENTRIES) {
         if (present == null || !present.contains(entry)) {
            missing.add(entry);
         }
      }

      return missing;
   }
}
