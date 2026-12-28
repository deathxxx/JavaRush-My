package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.homework.plugin.task.TaskStatus;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TaskStatusUpdateInfo {
   public String key;
   public TaskStatus status;
   public String title;
   public String quest;
   public Integer level;
}
