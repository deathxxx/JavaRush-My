package com.homework.plugin.task;

import com.homework.plugin.client.ServerEnum;
import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.client.dto.TaskListInfo;
import java.util.ArrayList;
import java.util.List;

public final class TaskListMapper {
   private TaskListMapper() {
   }

   public static TaskInfo toTaskInfo(TaskListInfo source) {
      if (source != null && source.key != null && !source.key.isBlank()) {
         TaskInfo result = new TaskInfo();
         result.key = source.key;
         result.title = source.title;
         result.teacher = source.teacher;
         result.reward = source.reward;
         result.rating = source.rating;
         result.premiumRequired = source.premiumRequired;
         result.difficulty = source.complexity;
         result.status = ServerEnum.orDefault(source.userStatus, TaskStatus.UNKNOWN);
         if (source.quest != null) {
            result.level = source.quest.level;
            result.lesson = source.quest.lesson;
            result.questTitle = source.quest.title;
            result.questServerKey = source.quest.key;
            result.questKey = Quest.QuestIdentifier.ofServerKey(source.quest.key);
         }

         return result;
      } else {
         return null;
      }
   }

   public static List<TaskInfo> toTaskInfoList(List<TaskListInfo> source) {
      List<TaskInfo> result = new ArrayList<>();
      if (source == null) {
         return result;
      }

      for (TaskListInfo item : source) {
         TaskInfo translated = toTaskInfo(item);
         if (translated != null) {
            result.add(translated);
         }
      }

      return result;
   }
}
