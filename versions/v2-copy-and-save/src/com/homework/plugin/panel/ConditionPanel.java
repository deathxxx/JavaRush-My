package com.homework.plugin.panel;

import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.task.Task;

public interface ConditionPanel {
   void animateValidationResult(TaskRunResult var1, Task var2);

   void applyValidationOutcomeOnly(TaskRunResult var1, Task var2);

   void startLoadingAnimation();

   void stopLoadingAnimation();

   Task getTask();

   void setTask(Task var1);

   void notifyTaskChanged(Task var1);

   void conditionUnavailable();

   void refresh();

   static boolean shows(ConditionPanel panel, Task task) {
      return panel != null && task != null && panel.getTask() == task;
   }
}
