package com.homework.plugin.service.lang;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

public final class TaskFolderRemoval {
   private TaskFolderRemoval() {
   }

   public static TaskFolderRemoval.Result remove(Path folder, TaskFolderRemoval.Remover remover) {
      try {
         remover.remove(folder);
         return new TaskFolderRemoval.Result(TaskFolderRemoval.Outcome.REMOVED, null);
      } catch (IOException e) {
         return new TaskFolderRemoval.Result(afterFailure(folder), e);
      }
   }

   static TaskFolderRemoval.Outcome afterFailure(Path folder) {
      if (Files.notExists(folder, LinkOption.NOFOLLOW_LINKS)) {
         return TaskFolderRemoval.Outcome.REMOVED;
      }

      if (!Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)) {
         return TaskFolderRemoval.Outcome.NOT_REMOVED;
      }

      try (DirectoryStream<Path> children = Files.newDirectoryStream(folder)) {
         return children.iterator().hasNext() ? TaskFolderRemoval.Outcome.NOT_REMOVED : TaskFolderRemoval.Outcome.EMPTY_FOLDER_LEFT;
      } catch (IOException | DirectoryIteratorException e) {
         return TaskFolderRemoval.Outcome.NOT_REMOVED;
      }
   }

   public enum Outcome {
      REMOVED,
      EMPTY_FOLDER_LEFT,
      NOT_REMOVED;

      public boolean readyForTemplate() {
         return this != NOT_REMOVED;
      }
   }

   @FunctionalInterface
   public interface Remover {
      void remove(Path var1) throws IOException;
   }

   public record Result(TaskFolderRemoval.Outcome outcome, IOException failure) {
   }
}
