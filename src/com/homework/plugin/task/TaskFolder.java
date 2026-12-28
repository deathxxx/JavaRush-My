package com.homework.plugin.task;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

public enum TaskFolder {
   FILES,
   EMPTY,
   GONE,
   UNKNOWN;

   public static TaskFolder of(Path folder) {
      if (Files.notExists(folder)) {
         return GONE;
      }

      if (!Files.isDirectory(folder)) {
         return UNKNOWN;
      }

      try (DirectoryStream<Path> children = Files.newDirectoryStream(folder)) {
         return children.iterator().hasNext() ? FILES : EMPTY;
      } catch (IOException | DirectoryIteratorException | SecurityException e) {
         return UNKNOWN;
      }
   }
}
