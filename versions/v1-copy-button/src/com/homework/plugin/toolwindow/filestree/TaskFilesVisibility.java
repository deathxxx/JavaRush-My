package com.homework.plugin.toolwindow.filestree;

import java.util.Set;

public final class TaskFilesVisibility {
   private static final Set<String> SKIPPED_DIRECTORIES = Set.of(
      "node_modules", "target", "build", "out", ".next", ".git", ".idea", ".gradle", "__pycache__", ".venv", "venv", "dist"
   );
   private static final Set<String> SKIPPED_FILES = Set.of("package-lock.json", "yarn.lock", "next-env.d.ts", ".DS_Store");

   private TaskFilesVisibility() {
   }

   public static boolean shouldShow(String name, boolean isDirectory) {
      if (name == null || name.isBlank()) {
         return false;
      } else {
         return isDirectory ? !SKIPPED_DIRECTORIES.contains(name) : !SKIPPED_FILES.contains(name);
      }
   }
}
