package com.homework.plugin.task;

public enum TaskStatus {
   UNKNOWN,
   ASSIGNED,
   IN_PROGRESS,
   SOLVED_FINAL,
   ASSIGNED_HIDDEN,
   PREASSIGNED,
   RESTRICTED,
   DISABLED,
   SOLVED;

   public static boolean isAvailableForUser(TaskStatus taskStatus) {
      return taskStatus == ASSIGNED || taskStatus == IN_PROGRESS;
   }
}
