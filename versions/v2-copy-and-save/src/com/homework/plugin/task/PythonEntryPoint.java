package com.homework.plugin.task;

import com.homework.plugin.service.lang.SolutionFileFilter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class PythonEntryPoint {
   private static final Pattern TASK_FILE = Pattern.compile("task\\d+\\.py");
   private static final Set<String> TEST_DIRECTORIES = Set.of("tests", "test");
   private static final String MAIN_FILE = "main.py";

   private PythonEntryPoint() {
   }

   public static boolean isSkippedDirectory(String directoryName) {
      if (directoryName != null && !directoryName.isEmpty()) {
         String lowered = directoryName.toLowerCase(Locale.ROOT);
         return lowered.startsWith(".") || SolutionFileFilter.isPythonServiceDirectory(lowered);
      } else {
         return false;
      }
   }

   public static String choose(List<String> relativePaths) {
      if (relativePaths != null && !relativePaths.isEmpty()) {
         List<String> python = new ArrayList<>();
         List<String> candidates = new ArrayList<>();

         for (String path : relativePaths) {
            if (path != null && path.endsWith(".py") && !inSkippedDirectory(path)) {
               python.add(path);
               if (!isTest(path)) {
                  candidates.add(path);
               }
            }
         }

         if (candidates.isEmpty()) {
            candidates = python;
         }

         if (candidates.isEmpty()) {
            return null;
         }

         if (candidates.size() == 1) {
            return candidates.get(0);
         }

         for (String path : candidates) {
            if (path.indexOf(47) < 0 && "main.py".equals(path.toLowerCase(Locale.ROOT))) {
               return path;
            }
         }

         for (String path : candidates) {
            if (path.indexOf(47) < 0 && TASK_FILE.matcher(path.toLowerCase(Locale.ROOT)).matches()) {
               return path;
            }
         }

         for (String path : candidates) {
            if (fileName(path).contains("task")) {
               return path;
            }
         }

         for (String path : candidates) {
            if (fileName(path).startsWith("bot")) {
               return path;
            }
         }

         return candidates.get(0);
      } else {
         return null;
      }
   }

   private static boolean inSkippedDirectory(String path) {
      String[] segments = path.split("/");

      for (int i = 0; i < segments.length - 1; i++) {
         if (isSkippedDirectory(segments[i])) {
            return true;
         }
      }

      return false;
   }

   private static boolean isTest(String path) {
      String[] segments = path.split("/");

      for (int i = 0; i < segments.length - 1; i++) {
         if (TEST_DIRECTORIES.contains(segments[i].toLowerCase(Locale.ROOT))) {
            return true;
         }
      }

      String name = segments[segments.length - 1].toLowerCase(Locale.ROOT);
      return name.startsWith("test_") || name.endsWith("_test.py") || name.equals("conftest.py");
   }

   private static String fileName(String path) {
      int slash = path.lastIndexOf(47);
      return slash < 0 ? path : path.substring(slash + 1);
   }

   public static boolean appliesTo(TaskProfile row) {
      return row.entryPoint() == TaskProfile.EntryPoint.PY_FILE;
   }

   public static boolean appliesTo(String normalizedKey) {
      return appliesTo(TaskProfileRows.forKey(normalizedKey));
   }
}
