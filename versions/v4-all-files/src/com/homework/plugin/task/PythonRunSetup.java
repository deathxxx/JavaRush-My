package com.homework.plugin.task;

import java.util.List;
import java.util.function.Supplier;

public final class PythonRunSetup {
   static final String PYTHON_MARATHON_QUEST = "Python marathon";

   private PythonRunSetup() {
   }

   public static boolean useEntryFolderAsWorkingDir(String normalizedKey, String questTitle) {
      return TaskProfileRows.forKey(normalizedKey).run().workDir() == TaskProfile.WorkDir.ENTRY_FOLDER || "Python marathon".equals(questTitle);
   }

   public static <M> M runModule(String normalizedKey, Supplier<M> entryFileModule, Supplier<List<M>> modulesWithPythonSdk) {
      if (!TaskKey.isPython2026(normalizedKey)) {
         return null;
      } else {
         List<M> valid = modulesWithPythonSdk.get();
         if (valid != null && !valid.isEmpty()) {
            M own = entryFileModule.get();
            return own != null && valid.contains(own) ? own : valid.get(0);
         } else {
            return null;
         }
      }
   }

   public static <M> boolean interpreterMissing(String normalizedKey, Supplier<List<M>> modulesWithPythonSdk) {
      if (!TaskKey.isPython2026(normalizedKey)) {
         return false;
      }

      List<M> valid = modulesWithPythonSdk.get();
      return valid == null || valid.isEmpty();
   }

   public static boolean runsOnlyInIdea(String normalizedKey) {
      return TaskKey.isJavaCourse(normalizedKey);
   }
}
