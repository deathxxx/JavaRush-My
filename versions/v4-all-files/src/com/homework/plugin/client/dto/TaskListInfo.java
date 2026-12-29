package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.homework.plugin.task.Complexity;
import com.homework.plugin.task.TaskStatus;
import com.homework.plugin.task.Teacher;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TaskListInfo {
   public String key;
   public String title;
   public Teacher teacher;
   public Integer reward;
   public Double rating;
   public Complexity complexity;
   public TaskStatus userStatus;
   public PremiumRequired premiumRequired;
   public TaskListInfo.QuestPosition quest;

   @JsonIgnoreProperties(ignoreUnknown = true)
   public static class QuestPosition {
      public Integer id;
      public String key;
      public String title;
      public Integer level;
      public Integer lesson;
   }
}
