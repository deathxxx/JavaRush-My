package com.homework.plugin.client.dto.publishgame;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ProjectInfo {
   public Integer id;
   public String key;
   public String title;
   public String description;
   public String taskKey;
   public Integer tasksTotal;
   public Integer tasksCompleted;
}
