package com.homework.plugin.client.dto;

import java.util.Date;

public class TaskTemplateInfo {
   public TaskFileInfo[] files;
   public String inputData;
   public TaskTemplateInfo.ContentTaskExecutionType executionType;
   public TaskTemplateInfo.ContentTaskStyleCheckType styleCheckType;
   public Date updatedTime;

   public enum ContentTaskExecutionType {
      UNKNOWN,
      ALLOW,
      DENY,
      PUBLISH,
      SQL;
   }

   public enum ContentTaskStyleCheckType {
      UNKNOWN,
      ALLOW,
      DENY;
   }
}
