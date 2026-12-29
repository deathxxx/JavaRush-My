package com.homework.plugin.visualtree;

import com.homework.plugin.task.PartKey;
import com.homework.plugin.task.TaskStatus;

public final class TaskCardClick {
   private TaskCardClick() {
   }

   public static TaskCardClick.Action decide(TaskStatus status, boolean lockedBySubscription, boolean clickedOnCard) {
      return decide(status, lockedBySubscription, clickedOnCard, true);
   }

   public static TaskCardClick.Action decide(TaskStatus status, boolean lockedBySubscription, boolean clickedOnCard, boolean showPreview) {
      return decide(status, lockedBySubscription, clickedOnCard, showPreview, null);
   }

   public static TaskCardClick.Action decide(TaskStatus status, boolean lockedBySubscription, boolean clickedOnCard, boolean showPreview, String taskKey) {
      if (!clickedOnCard) {
         return TaskCardClick.Action.NOTHING;
      }

      TaskStatus effective = status == null ? TaskStatus.UNKNOWN : status;
      switch (effective) {
         case SOLVED:
         case SOLVED_FINAL:
         case ASSIGNED:
         case ASSIGNED_HIDDEN:
         case IN_PROGRESS:
            return showPreview ? TaskCardClick.Action.SHOW_PREVIEW : TaskCardClick.Action.OPEN_DIRECTLY;
         case PREASSIGNED:
            if (!lockedBySubscription && isProjectPart(taskKey)) {
               return TaskCardClick.Action.PREVIOUS_PART_REQUIRED;
            }

            return lockedBySubscription ? TaskCardClick.Action.SUBSCRIPTION_REQUIRED : TaskCardClick.Action.UNAVAILABLE;
         default:
            return lockedBySubscription ? TaskCardClick.Action.SUBSCRIPTION_REQUIRED : TaskCardClick.Action.UNAVAILABLE;
      }
   }

   private static boolean isProjectPart(String taskKey) {
      return PartKey.isPart(taskKey);
   }

   public static boolean looksClickable(TaskStatus status, boolean lockedBySubscription, boolean onCard) {
      return looksClickable(status, lockedBySubscription, onCard, true, false);
   }

   public static boolean looksClickable(TaskStatus status, boolean lockedBySubscription, boolean onCard, boolean showPreview, boolean alreadyOpen) {
      TaskCardClick.Action action = decide(status, lockedBySubscription, onCard, showPreview);
      return action == TaskCardClick.Action.OPEN_DIRECTLY && alreadyOpen ? false : action != TaskCardClick.Action.NOTHING;
   }

   public enum Action {
      SHOW_PREVIEW,
      OPEN_DIRECTLY,
      SUBSCRIPTION_REQUIRED,
      UNAVAILABLE,
      PREVIOUS_PART_REQUIRED,
      NOTHING;
   }
}
