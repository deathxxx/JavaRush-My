package com.homework.plugin.service;

import com.homework.plugin.client.dto.TaskRunResult;

public enum PublishOutcome {
   READY,
   NO_ANSWER,
   NO_RESULT,
   PREMIUM_REQUIRED,
   NOT_COMPILED;

   public static PublishOutcome of(TaskRunResult result) {
      if (result == null) {
         return NO_ANSWER;
      } else if (result.errorCode != null && !result.errorCode.isBlank()) {
         return NO_RESULT;
      } else {
         TaskRunResult.TaskCompilationResult compilation = result.compilationResult;
         if (compilation == null) {
            return NO_RESULT;
         } else if (compilation.status == TaskRunResult.TaskJobResult.TaskJobResultStatus.PREMIUM_REQUIRED) {
            return PREMIUM_REQUIRED;
         } else if (compilation.status == TaskRunResult.TaskJobResult.TaskJobResultStatus.TIMEOUT) {
            return NO_ANSWER;
         } else if (compilation.compilationStatus == null) {
            return NO_RESULT;
         } else {
            return compilation.compilationStatus ? READY : NOT_COMPILED;
         }
      }
   }

   public String messageKey() {
      return switch (this) {
         case READY -> null;
         case NO_ANSWER -> "publish.no.answer";
         case NO_RESULT -> "publish.no.result";
         case PREMIUM_REQUIRED -> "validation.error.unavailable.premium";
         case NOT_COMPILED -> "publish.not.compiled";
      };
   }
}
