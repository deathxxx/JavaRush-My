package com.homework.plugin.client.dto.publishgame;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AppManageInfo {
   public String taskKey;
   public VisibilityStatus visibilityStatus;
}
