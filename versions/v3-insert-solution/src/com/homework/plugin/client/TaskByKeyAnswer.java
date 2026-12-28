package com.homework.plugin.client;

import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.client.dto.TaskListInfo;
import com.homework.plugin.task.TaskListMapper;

public record TaskByKeyAnswer(TaskByKeyAnswer.Kind kind, TaskInfo task) {
   public static TaskByKeyAnswer noAnswer() {
      return new TaskByKeyAnswer(TaskByKeyAnswer.Kind.NO_ANSWER, null);
   }

   public static TaskByKeyAnswer of(int statusCode, TaskListInfo body) {
      if (statusCode == 400 || statusCode == 404) {
         return new TaskByKeyAnswer(TaskByKeyAnswer.Kind.ABSENT, null);
      }

      if (statusCode != 200) {
         return noAnswer();
      }

      TaskInfo task = TaskListMapper.toTaskInfo(body);
      return task == null ? new TaskByKeyAnswer(TaskByKeyAnswer.Kind.ABSENT, null) : new TaskByKeyAnswer(TaskByKeyAnswer.Kind.FOUND, task);
   }

   public enum Kind {
      FOUND,
      ABSENT,
      NO_ANSWER;
   }
}
