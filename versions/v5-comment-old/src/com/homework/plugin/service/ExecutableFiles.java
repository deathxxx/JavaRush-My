package com.homework.plugin.service;

public final class ExecutableFiles {
   private ExecutableFiles() {
   }

   public static boolean shouldBeExecutable(String fileName) {
      if (fileName != null && !fileName.isBlank()) {
         String name = fileName.trim();
         return "gradlew".equals(name) || "mvnw".equals(name) || name.endsWith(".sh") || name.endsWith(".command");
      } else {
         return false;
      }
   }
}
