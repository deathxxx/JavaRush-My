package com.homework.plugin.task;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public final class TaskOnlyBuild {
   public static final String SWITCH = "javarush.plugin.task-only-build";
   public static final List<String> BUILD_SCRIPTS = List.of("build.gradle", "build.gradle.kts", "settings.gradle", "settings.gradle.kts", "pom.xml");
   private static final Pattern TASK_SEGMENT = Pattern.compile("task\\d+");
   private static final Pattern LEVEL_SEGMENT = Pattern.compile("level\\d+");
   private static final String PROJECT_SEGMENT = "project";

   private TaskOnlyBuild() {
   }

   public static boolean enabled(String property) {
      return property == null || !"false".equalsIgnoreCase(property.trim());
   }

   public static boolean buildBeforeRun(boolean incremental, boolean includeDependentModules, boolean includeRuntimeDependencies) {
      return incremental && includeDependentModules && includeRuntimeDependencies;
   }

   public static String taskFolderOf(String file, String currentTaskFolder) {
      if (file == null) {
         return null;
      }

      if (currentTaskFolder != null && !currentTaskFolder.isEmpty() && file.startsWith(currentTaskFolder + "/")) {
         return currentTaskFolder;
      }

      String[] parts = file.split("/");

      for (int i = parts.length - 2; i >= 0; i--) {
         if (TASK_SEGMENT.matcher(parts[i]).matches() || i > 0 && "project".equals(parts[i]) && LEVEL_SEGMENT.matcher(parts[i - 1]).matches()) {
            return String.join("/", Arrays.copyOfRange(parts, 0, i + 1));
         }
      }

      return null;
   }

   public static String folder(List<String> mainClassFiles, String currentTaskFolder, String launchFile) {
      if (mainClassFiles != null && !mainClassFiles.isEmpty()) {
         Set<String> folders = new LinkedHashSet<>();

         for (String file : mainClassFiles) {
            if (file == null || !file.endsWith(".java")) {
               return null;
            }

            String folder = taskFolderOf(file, currentTaskFolder);
            if (folder == null) {
               return null;
            }

            folders.add(folder);
         }

         if (folders.size() == 1) {
            return folders.iterator().next();
         }

         String launched = taskFolderOf(launchFile, currentTaskFolder);
         return launched != null && folders.contains(launched) ? launched : null;
      } else {
         return null;
      }
   }

   public static String underRoot(String rootPath, String filePath) {
      if (rootPath != null && filePath != null && !rootPath.isEmpty()) {
         String root = rootPath.endsWith("/") ? rootPath : rootPath + "/";
         return filePath.startsWith(root) && filePath.length() > root.length() ? filePath.substring(root.length()) : null;
      } else {
         return null;
      }
   }

   public static boolean defaultWorkingDirectory(String configured, String projectBase) {
      if (configured == null || configured.isBlank()) {
         return true;
      } else {
         return projectBase == null ? false : trimmed(configured.replace('\\', '/')).equals(trimmed(projectBase.replace('\\', '/')));
      }
   }

   private static String trimmed(String path) {
      String value = path.trim();

      while (value.length() > 1 && value.endsWith("/")) {
         value = value.substring(0, value.length() - 1);
      }

      return value;
   }

   public static boolean buildScriptOnPath(String folder, String mainFile, Predicate<String> exists) {
      if (folder != null && mainFile != null && mainFile.startsWith(folder + "/")) {
         String dir = "";
         String rest = mainFile;

         while (true) {
            for (String script : BUILD_SCRIPTS) {
               if (exists.test(dir.isEmpty() ? script : dir + "/" + script)) {
                  return true;
               }
            }

            int slash = rest.indexOf(47);
            if (slash < 0) {
               return false;
            }

            dir = dir.isEmpty() ? rest.substring(0, slash) : dir + "/" + rest.substring(0, slash);
            rest = rest.substring(slash + 1);
         }
      } else {
         return true;
      }
   }
}
