package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

public enum PremiumRequired {
   UNKNOWN,
   @JsonEnumDefaultValue
   PREMIUM,
   PREMIUM_PRO,
   PREMIUM_UNIV_BASE,
   PREMIUM_UNIV_STANDARD,
   PREMIUM_UNIV_PRO,
   PREMIUM_JAVA_SELF,
   PREMIUM_JAVA_UNIV_PRO,
   PREMIUM_PYTHON_SELF,
   PREMIUM_PYTHON_UNIV_PRO,
   PREMIUM_FRONTEND_SELF,
   PREMIUM_FRONTEND_UNIV_PRO,
   PREMIUM_DOCKER_SELF_VIDEO,
   PREMIUM_SQL_SELF,
   PREMIUM_C_SHARP_SELF,
   PREMIUM_CHATGPT_APPS_SELF,
   PREMIUM_GO_SELF,
   PREMIUM_KOTLIN_SELF,
   PREMIUM_CPP_SELF,
   PREMIUM_SWIFT_SELF,
   PREMIUM_SPRING_SELF,
   PREMIUM_SPRING_A_SELF,
   PREMIUM_SPRING_B_SELF,
   PREMIUM_SPRING_C_SELF,
   PREMIUM_CLAUDE_CODE_SELF,
   PREMIUM_CLAUDE_CODE_UNIV_PRO;

   public static boolean isTaskLocked(PremiumRequired premiumRequired) {
      return premiumRequired != null && premiumRequired != UNKNOWN;
   }
}
