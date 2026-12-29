package com.homework.plugin.task;

import java.util.Collection;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.regex.Pattern;

public final class Java2026Gradle {
   public static final String PROPERTY = "javarush.plugin.java2026-gradle";
   public static final int AUTO_FIRST_LEVEL = 45;
   public static final int AUTO_LAST_LEVEL = 68;
   public static final int MIN_IDE_BASELINE = 261;
   public static final int KEEP_LINKED = 3;
   public static final Set<String> GRADLE_ROOT_FILES = Set.of("build.gradle", "build.gradle.kts", "settings.gradle", "settings.gradle.kts");
   private static final Pattern TASK_FOLDER = Pattern.compile("[^/\\\\.]+/[^/\\\\.]+/java2026/level\\d+/[^/\\\\.]+");
   private static final List<String> LINK_PREFERENCE = List.of("build.gradle.kts", "build.gradle", "settings.gradle.kts", "settings.gradle");
   public static final Set<String> BUILD_OUTPUT_FOLDERS = Set.of("build", ".gradle", "out", ".kotlin");

   private Java2026Gradle() {
   }

   public static boolean autoLinkEnabled() {
      return autoLinkEnabled(System.getProperty("javarush.plugin.java2026-gradle"));
   }

   public static boolean autoLinkEnabled(String rawValue) {
      return rawValue == null || !"false".equalsIgnoreCase(rawValue.trim());
   }

   public static boolean autoManaged(String normalizedKey) {
      if (!TaskKey.isJava2026(normalizedKey)) {
         return false;
      }

      OptionalInt level = TaskKey.levelOf(normalizedKey);
      return level.isPresent() && level.getAsInt() >= 45 && level.getAsInt() <= 68;
   }

   public static boolean isGradleRootFile(String name) {
      return name != null && GRADLE_ROOT_FILES.contains(name);
   }

   public static boolean isGradleRoot(Collection<String> namesInFolder) {
      if (namesInFolder == null) {
         return false;
      }

      for (String name : namesInFolder) {
         if (isGradleRootFile(name)) {
            return true;
         }
      }

      return false;
   }

   public static String scriptToLink(Collection<String> namesInFolder) {
      if (namesInFolder == null) {
         return null;
      }

      for (String candidate : LINK_PREFERENCE) {
         if (namesInFolder.contains(candidate)) {
            return candidate;
         }
      }

      return null;
   }

   public static boolean laysWrapper(String normalizedKey, boolean courseProject, Collection<String> namesInFolder) {
      return courseProject && autoManaged(normalizedKey) && isGradleRoot(namesInFolder);
   }

   public static String keyOfFolder(String pathFromSrc) {
      return pathFromSrc != null && TASK_FOLDER.matcher(pathFromSrc).matches() ? pathFromSrc.replace('/', '.') : null;
   }

   public static boolean autoManagedFolder(String pathFromSrc) {
      String key = keyOfFolder(pathFromSrc);
      return key != null && autoManaged(key);
   }

   public static String pathFromSrc(String srcPath, String path) {
      if (srcPath != null && !srcPath.isEmpty() && path != null) {
         String root = srcPath.endsWith("/") ? srcPath : srcPath + "/";
         return path.startsWith(root) && path.length() != root.length() ? path.substring(root.length()) : null;
      } else {
         return null;
      }
   }

   public static boolean needsNewerIde(String normalizedKey, int ideBaseline) {
      return TaskKey.isJava2026(normalizedKey) && ideBaseline < 261;
   }

   public static boolean skipsWhenChoosingFiles(String normalizedKey, String childOfTaskRoot) {
      return childOfTaskRoot != null && TaskKey.isJava2026(normalizedKey) && BUILD_OUTPUT_FOLDERS.contains(childOfTaskRoot);
   }
}
