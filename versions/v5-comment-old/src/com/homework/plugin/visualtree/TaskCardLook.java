package com.homework.plugin.visualtree;

import com.homework.plugin.task.Task;

public record TaskCardLook(
   String taskKey,
   String status,
   String teacher,
   String premium,
   String complexityName,
   double rating,
   int reward,
   String title,
   String questTitle,
   int level,
   int lesson,
   int facesGeneration,
   boolean brightTheme
) {
   public static TaskCardLook of(Task task, int facesGeneration, boolean brightTheme) {
      return task == null
         ? null
         : new TaskCardLook(
            task.getKey(),
            name(task.getTaskStatus()),
            name(task.getTeacher()),
            name(task.getPremiumRequired()),
            name(task.getComplexity()),
            task.getRating(),
            task.getReward(),
            task.getTitle(),
            task.getQuestTitle(),
            task.getLevel(),
            task.getLesson(),
            facesGeneration,
            brightTheme
         );
   }

   private static String name(Enum<?> value) {
      return value == null ? null : value.name();
   }
}
