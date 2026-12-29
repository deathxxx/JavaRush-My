package com.homework.plugin.client.dto.v2;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.homework.plugin.client.dto.TaskRunUserSolution;
import java.util.List;

@JsonInclude(Include.NON_NULL)
public class TaskRunBodyV2 {
   public List<TaskRunBodyV2.File> files;
   public List<TaskRunUserSolution.Runner2JobType> jobTypes;

   public TaskRunBodyV2() {
   }

   public TaskRunBodyV2(List<TaskRunBodyV2.File> files, List<TaskRunUserSolution.Runner2JobType> jobTypes) {
      this.files = files;
      this.jobTypes = jobTypes;
   }

   @JsonInclude(Include.NON_NULL)
   public static class File {
      public String path;
      public String content;

      public File() {
      }

      public File(String path, String content) {
         this.path = path;
         this.content = content;
      }
   }
}
