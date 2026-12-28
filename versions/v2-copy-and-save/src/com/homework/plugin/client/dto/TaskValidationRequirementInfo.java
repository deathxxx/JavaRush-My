package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TaskValidationRequirementInfo {
   public TaskValidationRequirementInfo.TaskValidationRequirementStatus status;
   public String description;
   public PremiumRequired premiumRequired;
   public TaskValidationRequirementInfo.TaskValidationRequirementRecommendationInfo recommendation;

   @JsonIgnoreProperties(ignoreUnknown = true)
   public static class TaskValidationRequirementRecommendationInfo {
      public String description;
      public String teacher;
      public PremiumRequired premiumRequired;
   }

   public enum TaskValidationRequirementStatus {
      UNKNOWN,
      SUCCESS,
      FAILED;

      public static boolean isShownAsFailed(TaskValidationRequirementInfo.TaskValidationRequirementStatus status) {
         return status == FAILED;
      }

      public static boolean isHiddenByServer(TaskValidationRequirementInfo.TaskValidationRequirementStatus status) {
         return status == null || status == UNKNOWN;
      }
   }
}
