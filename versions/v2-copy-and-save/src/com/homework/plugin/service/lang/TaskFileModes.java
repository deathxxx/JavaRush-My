package com.homework.plugin.service.lang;

import com.homework.plugin.service.ExecutableFiles;
import com.homework.plugin.task.TaskKey;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class TaskFileModes {
   private TaskFileModes() {
   }

   public static boolean executableOnWrite(String normalizedKey, String fileName) {
      return TaskKey.isJava2026(normalizedKey) && ExecutableFiles.shouldBeExecutable(fileName);
   }

   public static void applyAfterWrite(String normalizedKey, Path file, Logger log) {
      Path name = file == null ? null : file.getFileName();
      if (name != null && executableOnWrite(normalizedKey, name.toString())) {
         if (!file.toFile().setExecutable(true, false)) {
            log.log(Level.INFO, "Cannot make a task file executable: " + name);
         }
      }
   }
}
