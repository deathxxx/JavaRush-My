package com.homework.plugin.task;

import java.util.Objects;

public final class ResetOutcome {
   private ResetOutcome() {
   }

   public static boolean isSolved(TaskStatus status) {
      return status == TaskStatus.SOLVED || status == TaskStatus.SOLVED_FINAL;
   }

   public static boolean resetsStatus(String taskKey) {
      return PartKey.isPart(taskKey);
   }

   public static boolean succeeded(String taskKey, TaskStatus before, TaskStatus after) {
      if (!resetsStatus(taskKey)) {
         return true;
      } else if (Objects.isNull(after) || after == TaskStatus.UNKNOWN) {
         return true;
      } else {
         return !isSolved(before) ? true : !isSolved(after);
      }
   }
}
