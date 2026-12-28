package com.homework.plugin.task;

import java.util.regex.Pattern;

public record TaskKind(String name, String buildFile, String keyMask, TaskProfile.Run run, TaskProfile.EntryPoint entryPoint) {
   public TaskKind {
      if (name != null && !name.isBlank()) {
         if (buildFile == null || !buildFile.isBlank() && !buildFile.contains("/") && !buildFile.contains("\\")) {
            if (keyMask != null) {
               Pattern.compile(keyMask);
            }
         } else {
            throw new IllegalArgumentException("признак вида — имя файла в корне папки задачи: " + buildFile);
         }
      } else {
         throw new IllegalArgumentException("у вида задачи есть имя");
      }
   }

   public static TaskKind of(String name, String buildFile) {
      return new TaskKind(name, buildFile, null, null, null);
   }

   public boolean isPlain() {
      return this.buildFile == null && this.keyMask == null;
   }
}
