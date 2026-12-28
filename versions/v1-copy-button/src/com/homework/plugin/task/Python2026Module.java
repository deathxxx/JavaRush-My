package com.homework.plugin.task;

import java.util.Collection;

public final class Python2026Module {
   public static final String NAME = "python2026";
   public static final String IML = "python2026.iml";
   public static final String TYPE = "PYTHON_MODULE";

   private Python2026Module() {
   }

   public static String courseFolder(String normalizedKey) {
      if (!TaskKey.isPython2026(normalizedKey)) {
         return null;
      }

      String[] parts = normalizedKey.split("\\.");
      return parts.length >= 4 && !parts[0].isEmpty() && !parts[1].isEmpty() && "python2026".equals(parts[2])
         ? "src/" + parts[0] + "/" + parts[1] + "/python2026"
         : null;
   }

   public static Python2026Module.Step plan(String folder, boolean anyPythonSdk, boolean moduleExists, boolean imlOnDisk, Collection<String> roots) {
      if (folder == null || anyPythonSdk) {
         return Python2026Module.Step.NONE;
      }

      if (!moduleExists) {
         return imlOnDisk ? Python2026Module.Step.NONE : Python2026Module.Step.CREATE;
      }

      if (roots != null) {
         for (String root : roots) {
            if (folder.equals(trimSlashes(root))) {
               return Python2026Module.Step.NONE;
            }
         }
      }

      return Python2026Module.Step.ADD_ROOT;
   }

   private static String trimSlashes(String path) {
      if (path == null) {
         return "";
      }

      String result = path.replace('\\', '/');

      while (result.startsWith("/")) {
         result = result.substring(1);
      }

      while (result.endsWith("/")) {
         result = result.substring(0, result.length() - 1);
      }

      return result;
   }

   public enum Step {
      NONE,
      CREATE,
      ADD_ROOT;
   }
}
