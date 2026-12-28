package com.homework.plugin.task;

import java.util.regex.Pattern;

public final class PackagePath {
   private static final Pattern SPRING_DIR = Pattern.compile("spring\\d+/");
   private static final String[] COURSE_MARKERS = new String[]{
      "web/", "python/", "sql/", "system/", "chatgptapp/", "fullstack/", "claude/", "csharp/", "cpp/", "golang/", "kotlin/", "swift/", "java/"
   };
   private static final String[] JAVA_COURSE_MARKERS = new String[]{"javarush/task/", "codegym/task/"};

   public static String relativeTo(String path, String sourceRoot) {
      String tail = tailOf(path, sourceRoot);
      return tail == null ? null : tail.replace('/', '.');
   }

   private static String tailOf(String path, String sourceRoot) {
      if (path != null && sourceRoot != null && !sourceRoot.isEmpty()) {
         String normalizedPath = path.replace('\\', '/');
         String normalizedRoot = sourceRoot.replace('\\', '/');
         if (normalizedRoot.endsWith("/")) {
            normalizedRoot = normalizedRoot.substring(0, normalizedRoot.length() - 1);
         }

         if (!normalizedPath.startsWith(normalizedRoot)) {
            return null;
         }

         String tail = normalizedPath.substring(normalizedRoot.length());

         while (tail.startsWith("/")) {
            tail = tail.substring(1);
         }

         return tail.isEmpty() ? null : tail;
      } else {
         return null;
      }
   }

   private PackagePath() {
   }

   public static String after(String path, String marker) {
      if (path != null && marker != null && path.contains(marker)) {
         String[] parts = path.split(Pattern.quote(marker), 2);
         return parts.length < 2 ? null : parts[1].replaceAll("/", ".");
      } else {
         return null;
      }
   }

   public static String afterSpringQuest(String path) {
      if (path == null) {
         return null;
      }

      String[] parts = SPRING_DIR.split(path, 2);
      return parts.length < 2 ? null : parts[1].replaceAll("/", ".");
   }

   private static boolean isJavaCoursePath(String path) {
      for (String marker : JAVA_COURSE_MARKERS) {
         if (path.contains(marker)) {
            return true;
         }
      }

      return false;
   }

   public static String forTreeView(String path, String sourceRoot) {
      String tail = tailOf(path, sourceRoot);
      if (tail == null) {
         return null;
      }

      if (isJavaCoursePath(tail)) {
         return tail.replace('/', '.');
      }

      String afterSpring = afterSpringQuest(tail);
      if (afterSpring != null) {
         return afterSpring;
      }

      for (String marker : COURSE_MARKERS) {
         String afterMarker = after(tail, marker);
         if (afterMarker != null) {
            return afterMarker;
         }
      }

      return tail.replace('/', '.');
   }
}
