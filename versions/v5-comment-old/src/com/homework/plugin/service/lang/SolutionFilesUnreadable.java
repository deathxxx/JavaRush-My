package com.homework.plugin.service.lang;

public final class SolutionFilesUnreadable extends RuntimeException {
   private final String relativePath;

   public SolutionFilesUnreadable(String relativePath, Throwable cause) {
      super("Cannot read solution file: " + relativePath, cause);
      this.relativePath = relativePath;
   }

   public String getRelativePath() {
      return this.relativePath;
   }
}
