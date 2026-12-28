package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class QuestLevelInfo {
   public Integer level;
   public String title;
   public Integer lessonsCount;
   public String userStatus;
}
