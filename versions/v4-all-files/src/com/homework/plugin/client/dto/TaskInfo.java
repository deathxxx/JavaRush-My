package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.homework.plugin.task.Complexity;
import com.homework.plugin.task.Quest;
import com.homework.plugin.task.TaskStatus;
import com.homework.plugin.task.Teacher;

public class TaskInfo {
   public String questServerKey;
   public String key;
   public Teacher teacher;
   public TaskStatus status;
   public Integer reward;
   public String title;
   public Integer level;
   public String levelTitle;
   public Integer lesson;
   public Double rating;
   public Complexity difficulty;
   @JsonIgnore
   public Quest.QuestIdentifier questKey;
   public String questTitle;
   public PremiumRequired premiumRequired;

   @JsonProperty("questKey")
   public void setQuestKeyFromServer(String rawKey) {
      this.questServerKey = rawKey;
      this.questKey = Quest.QuestIdentifier.ofServerKey(rawKey);
   }
}
