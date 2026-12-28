package com.homework.plugin.task;

import java.util.Objects;

public final class TaskRebind {
   private TaskRebind() {
   }

   public static Task rebind(Task previous, TaskTree newTree) {
      if (!Objects.isNull(previous) && !Objects.isNull(newTree) && !Objects.isNull(previous.getKey())) {
         Task fresh = newTree.getTaskByTaskKey(previous.getKey());
         if (!Objects.isNull(fresh) && fresh != previous) {
            carryOver(previous, fresh);
            return fresh;
         } else {
            return previous;
         }
      } else {
         return previous;
      }
   }

   static void carryOver(Task previous, Task fresh) {
      if (Objects.isNull(fresh.getCondition()) && !Objects.isNull(previous.getCondition())) {
         fresh.setCondition(previous.getCondition());
      }

      if (Objects.isNull(fresh.getConditionHtml()) && !Objects.isNull(previous.getConditionHtml())) {
         fresh.setConditionHtml(previous.getConditionHtml());
      }

      if (Objects.isNull(fresh.getRequirements()) && !Objects.isNull(previous.getRequirements())) {
         fresh.setRequirements(previous.getRequirements());
      }
   }
}
