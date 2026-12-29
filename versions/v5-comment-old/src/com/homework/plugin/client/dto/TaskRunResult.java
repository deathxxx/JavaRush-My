package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TaskRunResult {
   public TaskRunResult.TaskExecutionResult executionResult;
   public TaskRunResult.TaskValidationResult validationResult;
   public TaskRunResult.TaskStyleCheckResult styleCheckResult;
   public TaskRunResult.TaskCompilationResult compilationResult;
   public String errorCode;
   public String gameUrl;
   public Integer fileProtocolVersion;

   @JsonIgnoreProperties(ignoreUnknown = true)
   public static class TaskCompilationResult extends TaskRunResult.TaskJobResult {
      public Boolean compilationStatus;
      public String compilationOutput;
      public TaskRunResult.TaskCompilationResult.TaskCompilationErrorInfo[] compilationErrors;

      @JsonIgnoreProperties(ignoreUnknown = true)
      public static class TaskCompilationErrorInfo {
         public long failCode;
         public String compilerCode;
         public String compilerMessage;
         public String fileName;
         public long errorPosition;
         public long errorColumn;
         public long errorLine;
         public long startPosition;
         public long endPosition;
      }
   }

   @JsonIgnoreProperties(ignoreUnknown = true)
   public static class TaskExecutionResult extends TaskRunResult.TaskCompilationResult {
      public Boolean executionStatus;
      public String executionOutput;
      public String executionErrorOutput;
      public TaskRunResult.TaskExecutionResult.TaskExecutionErrorInfo[] executionErrors;

      public static class TaskExecutionErrorInfo {
         public String exceptionClassName;
         public String trace;
         public long lineNumber;
         public String fileName;
         public String methodName;
         public String recommendation;
      }
   }

   @JsonIgnoreProperties(ignoreUnknown = true)
   public abstract static class TaskJobResult {
      public Integer id;
      public TaskRunResult.TaskJobResult.TaskJobType type;
      public String taskKey;
      public Integer duration;
      public TaskRunResult.TaskJobResult.TaskJobResultStatus status;
      public PremiumRequired premiumRequired;

      @JsonIgnoreProperties(ignoreUnknown = true)
      public enum TaskJobResultStatus {
         UNKNOWN,
         SUCCESS,
         TIMEOUT,
         ERROR,
         PREMIUM_REQUIRED;
      }

      @JsonIgnoreProperties(ignoreUnknown = true)
      public enum TaskJobType {
         UNKNOWN,
         COMPILATION,
         EXECUTION,
         VALIDATION,
         STYLE_CHECK,
         GWT_PUBLISH,
         SQL_EXECUTION;
      }
   }

   @JsonIgnoreProperties(ignoreUnknown = true)
   public static class TaskStyleCheckResult extends TaskRunResult.TaskJobResult {
      public Boolean stylecheckStatus;
      public String stylecheckOutput;
      public TaskRunResult.TaskStyleCheckResult.TaskStyleCheckErrorInfo[] stylecheckErrors;

      public static class TaskStyleCheckErrorInfo {
         public String fileName;
         public String source;
         public String falureKey;
         public String severity;
         public long line;
         public long column;
         public String message;
         public PremiumRequired premiumRequired;
      }
   }

   @JsonIgnoreProperties(ignoreUnknown = true)
   public static class TaskValidationResult extends TaskRunResult.TaskCompilationResult {
      public Boolean validationStatus;
      public TaskValidationRequirementInfo[] validationRequirements;
      public Integer rewardDarkMatter;
      public Integer yourAttempts;
      public Double averageAttempts;
      public Integer youBetterThen;
      public Integer userSolvedCount;
   }
}
