package com.homework.plugin.task;

import java.util.Collection;
import java.util.function.Supplier;

public final class RunFork {
   private RunFork() {
   }

   static boolean byExecutor(TaskProfile.RunKind kind) {
      return kind == TaskProfile.RunKind.COURSE_COMMAND || kind == TaskProfile.RunKind.PSQL;
   }

   public static boolean asksFolder(TaskProfile row) {
      if (byExecutor(row.run().kind())) {
         return true;
      }

      for (TaskKind kind : row.kinds()) {
         if (kind.run() != null && byExecutor(kind.run().kind())) {
            return true;
         }
      }

      return false;
   }

   public static RunFork.Branch of(TaskProfile.Run run) {
      if (byExecutor(run.kind())) {
         return RunFork.Branch.COURSE_COMMAND;
      } else {
         return run.kind() == TaskProfile.RunKind.NONE ? RunFork.Branch.NONE : RunFork.Branch.MODULE;
      }
   }

   public static RunFork.Choice choose(TaskProfile row, String normalizedKey, Supplier<Collection<String>> rootNames) {
      if (!asksFolder(row)) {
         return new RunFork.Choice(RunFork.Branch.MODULE, row.run(), null);
      }

      Collection<String> names = rootNames.get();
      TaskProfile.Run run = TaskProfiles.runOf(row, TaskProfiles.kindOf(row, names, normalizedKey));
      return new RunFork.Choice(of(run), run, names);
   }

   public enum Branch {
      MODULE,
      COURSE_COMMAND,
      NONE;
   }

   public record Choice(RunFork.Branch branch, TaskProfile.Run run, Collection<String> rootNames) {
   }
}
