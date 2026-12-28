package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Date;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TaskRunUserSolution {
   public TaskFileInfo[] files;
   public Date updatedTime;
   public String inputData;
   public List<TaskRunUserSolution.Runner2JobType> jobTypes;

   public enum Runner2JobType {
      UNKNOWN,
      EXECUTE,
      VALIDATE,
      STYLE_CHECK,
      COMPILE,
      SQL_EXECUTE;
   }
}
