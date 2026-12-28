package com.homework.plugin.task;

import java.util.List;

public final class Java2026Jackson {
   public static final String GROUP = "tools.jackson.core";
   public static final String ARTIFACT = "jackson-databind";
   public static final String VERSION = "3.1.8";
   public static final String MAVEN_ID = "tools.jackson.core:jackson-databind:3.1.8";
   public static final String LIBRARY_NAME = "jackson-3";
   public static final String LIBRARY_DIR = "libraries/jackson-3";
   public static final String REPOSITORY_KIND = "repository";
   public static final String PROJECT_LEVEL = "project";

   private Java2026Jackson() {
   }

   public static Java2026Jackson.Library library(
      boolean exists, String kindId, String mavenId, List<String> classesUrls, int classesFiles, String projectBasePath
   ) {
      if (!exists) {
         return Java2026Jackson.Library.ABSENT;
      }

      if (kindId != null) {
         return "repository".equals(kindId) && "tools.jackson.core:jackson-databind:3.1.8".equals(mavenId)
            ? Java2026Jackson.Library.LEGACY
            : Java2026Jackson.Library.FOREIGN;
      }

      List<String> urls = classesUrls == null ? List.of() : classesUrls;

      for (String url : urls) {
         if (!isOurRoot(url, projectBasePath)) {
            return Java2026Jackson.Library.FOREIGN;
         }
      }

      return !urls.isEmpty() && classesFiles == urls.size() ? Java2026Jackson.Library.READY : Java2026Jackson.Library.EMPTY;
   }

   public static boolean isOurRoot(String url, String projectBasePath) {
      if (url != null && projectBasePath != null && !projectBasePath.isEmpty()) {
         String base = projectBasePath.endsWith("/") ? projectBasePath.substring(0, projectBasePath.length() - 1) : projectBasePath;
         String prefix = "jar://" + base + "/libraries/jackson-3/";
         String suffix = ".jar!/";
         if (url.regionMatches(true, 0, prefix, 0, prefix.length()) && url.endsWith(suffix) && url.length() > prefix.length() + suffix.length()) {
            String name = url.substring(prefix.length(), url.length() - "!/".length());
            return name.indexOf(47) < 0 && name.indexOf(92) < 0;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static Java2026Jackson.Action action(
      String normalizedKey, boolean autoEditsEnabled, Java2026Jackson.Library library, boolean dependency, boolean downloadAllowed
   ) {
      if (!autoEditsEnabled || !TaskKey.isJava2026(normalizedKey) || library == null || library == Java2026Jackson.Library.FOREIGN) {
         return Java2026Jackson.Action.NONE;
      } else if (library == Java2026Jackson.Library.READY) {
         return addsDependency(library, dependency) ? Java2026Jackson.Action.ADD_DEPENDENCY : Java2026Jackson.Action.NONE;
      } else {
         return downloadAllowed ? Java2026Jackson.Action.DOWNLOAD : Java2026Jackson.Action.NONE;
      }
   }

   public static boolean addsDependency(Java2026Jackson.Library library, boolean dependency) {
      return library == Java2026Jackson.Library.READY && !dependency;
   }

   public static boolean isOurDependency(String libraryLevel, String libraryName) {
      return "project".equals(libraryLevel) && "jackson-3".equals(libraryName);
   }

   public enum Action {
      NONE,
      DOWNLOAD,
      ADD_DEPENDENCY;
   }

   public enum Library {
      ABSENT,
      FOREIGN,
      LEGACY,
      EMPTY,
      READY;
   }
}
