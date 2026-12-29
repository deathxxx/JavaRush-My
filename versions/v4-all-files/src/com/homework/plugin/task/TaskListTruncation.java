package com.homework.plugin.task;

public final class TaskListTruncation {
   public static final int SERVER_LIMIT = 1000;

   private TaskListTruncation() {
   }

   public static boolean looksTruncated(int taskCount) {
      return taskCount == 1000;
   }
}
