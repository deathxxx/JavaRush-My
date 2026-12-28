package com.homework.plugin.client;

import com.homework.plugin.client.dto.JarErrorCode;
import com.homework.plugin.client.dto.PremiumRequired;
import com.homework.plugin.client.dto.TaskErrorResult;
import java.util.function.BooleanSupplier;

public final class RunErrorDecision {
   static final int REQUEST_TOO_LARGE = 413;
   static final int SERVER_TEXT_MAX = 500;

   private RunErrorDecision() {
   }

   public static RunErrorDecision.Kind decideAnswered(int statusCode, TaskErrorResult error) {
      RunErrorDecision.Kind v2 = decideV2(error);
      return v2 != null ? v2 : decide(error.code, error.premiumRequired, error.message, () -> true, () -> serverCoped(statusCode));
   }

   static RunErrorDecision.Kind decideV2(TaskErrorResult error) {
      if (JarErrorCode.SIZE_LIMIT_EXCEEDED.equals(error.code) && error.sizeLimit != null && error.sizeLimit.path != null && !error.sizeLimit.path.isBlank()) {
         return RunErrorDecision.Kind.SIZE_LIMIT_FILE;
      } else if (JarErrorCode.INVALID_ARGUMENT.equals(error.code) && error.invalidPath != null) {
         return RunErrorDecision.Kind.INVALID_PATH;
      } else {
         return JarErrorCode.INVALID_ARGUMENT.equals(error.code) && error.onlyResources != null && !error.onlyResources.isEmpty()
            ? RunErrorDecision.Kind.ONLY_RESOURCES
            : null;
      }
   }

   public static RunErrorDecision.Kind decideByStatus(int statusCode) {
      return statusCode == 413 ? RunErrorDecision.Kind.SIZE_LIMIT : null;
   }

   public static boolean serverCoped(int statusCode) {
      return statusCode != 502 && statusCode != 503 && statusCode != 504;
   }

   public static RunErrorDecision.Kind decide(
      JarErrorCode code, PremiumRequired premiumRequired, BooleanSupplier internetAvailable, BooleanSupplier serverAvailable
   ) {
      return decide(code, premiumRequired, null, internetAvailable, serverAvailable);
   }

   public static RunErrorDecision.Kind decide(
      JarErrorCode code, PremiumRequired premiumRequired, String message, BooleanSupplier internetAvailable, BooleanSupplier serverAvailable
   ) {
      if (JarErrorCode.TASK_SOLVED.equals(code)) {
         return RunErrorDecision.Kind.TASK_SOLVED;
      } else if (JarErrorCode.TOO_MANY_REQUESTS_PER_DAY.equals(code)) {
         return RunErrorDecision.Kind.TOO_MANY_PER_DAY;
      } else if (JarErrorCode.TOO_MANY_REQUESTS.equals(code)) {
         return RunErrorDecision.Kind.TOO_MANY;
      } else if (JarErrorCode.TASK_NO_JAVA_FILES_ERROR.equals(code)) {
         return RunErrorDecision.Kind.NO_FILES;
      } else if (JarErrorCode.SIZE_LIMIT_EXCEEDED.equals(code)) {
         return RunErrorDecision.Kind.SIZE_LIMIT;
      } else if (PremiumRequired.PREMIUM_PRO == premiumRequired) {
         return RunErrorDecision.Kind.PREMIUM_PRO;
      } else if (JarErrorCode.TASK_UNAVAILABLE.equals(code) && PremiumRequired.PREMIUM == premiumRequired) {
         return RunErrorDecision.Kind.UNAVAILABLE_PREMIUM;
      } else if (JarErrorCode.TASK_UNAVAILABLE.equals(code)) {
         return RunErrorDecision.Kind.UNAVAILABLE;
      } else if (JarErrorCode.AUTHORIZATION_ERROR.equals(code) || JarErrorCode.UNKNOWN_USER.equals(code)) {
         return RunErrorDecision.Kind.SESSION_EXPIRED;
      } else if (serverText(code, message) != null) {
         return RunErrorDecision.Kind.SERVER_REFUSED;
      } else if (!internetAvailable.getAsBoolean()) {
         return RunErrorDecision.Kind.NO_INTERNET;
      } else {
         return !serverAvailable.getAsBoolean() ? RunErrorDecision.Kind.NO_SERVER : RunErrorDecision.Kind.UNKNOWN;
      }
   }

   public static String serverText(JarErrorCode code, String message) {
      if (!JarErrorCode.INVALID_ARGUMENT.equals(code) && !JarErrorCode.RUNNER_UNAVAILABLE.equals(code)) {
         return null;
      } else if (message != null && !message.isBlank()) {
         String text = message.strip();
         return text.length() > 500 ? text.substring(0, 500).strip() + "…" : text;
      } else {
         return null;
      }
   }

   public enum Kind {
      TASK_SOLVED,
      TOO_MANY_PER_DAY,
      TOO_MANY,
      NO_FILES,
      SIZE_LIMIT,
      PREMIUM_PRO,
      UNAVAILABLE_PREMIUM,
      UNAVAILABLE,
      SESSION_EXPIRED,
      NO_INTERNET,
      NO_SERVER,
      UNKNOWN,
      SERVER_REFUSED,
      SIZE_LIMIT_FILE,
      INVALID_PATH,
      ONLY_RESOURCES;
   }
}
