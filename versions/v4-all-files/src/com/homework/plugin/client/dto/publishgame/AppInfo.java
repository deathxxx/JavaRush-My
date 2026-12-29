package com.homework.plugin.client.dto.publishgame;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AppInfo {
   public Integer id;
   public String projectKey;
   public String title;
   public String iconUrl;
   public String coverUrl;
   public String pictureUrl;
   public String pageUrl;
   public String appUrl;
   public VisibilityStatus visibilityStatus;
   public Long publishedTime;
}
