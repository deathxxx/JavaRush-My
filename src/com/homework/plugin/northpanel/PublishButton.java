package com.homework.plugin.northpanel;

import com.homework.plugin.task.Task;

public final class PublishButton {
   private PublishButton() {
   }

   public static boolean shownFor(Task task) {
      return task != null && task.getKey() != null && task.getKey().contains(".games.");
   }
}
