package com.homework.plugin.ui;

import com.homework.plugin.client.dto.PremiumRequired;
import com.homework.plugin.task.TaskStatus;
import com.homework.plugin.task.Teacher;

public record TaskCardImageKey(Teacher teacher, TaskStatus status, int ratingSteps, boolean locked) {
   public static final int MAX_RATING_STEPS = 10;

   public static TaskCardImageKey of(Teacher teacher, TaskStatus taskStatus, double taskRating, PremiumRequired premiumRequired) {
      boolean locked = !TaskStatus.isAvailableForUser(taskStatus);
      TaskStatus badge = PremiumRequired.isTaskLocked(premiumRequired) ? TaskStatus.DISABLED : taskStatus;
      return new TaskCardImageKey(teacher, badge, ratingSteps(taskRating), locked);
   }

   public static int ratingSteps(double rating) {
      if (Double.isNaN(rating) || rating <= 0.0) {
         return 0;
      }

      if (rating >= 5.0) {
         return 10;
      }

      int full = (int)Math.floor(rating);
      boolean half = rating - full > 0.0;
      return full * 2 + (half ? 1 : 0);
   }
}
