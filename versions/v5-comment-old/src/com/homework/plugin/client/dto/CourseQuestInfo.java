package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CourseQuestInfo {
   public Integer id;
   public String key;
   public String title;
   public Integer levelsCount;
   public Integer userLevel;
}
