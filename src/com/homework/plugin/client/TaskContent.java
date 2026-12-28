package com.homework.plugin.client;

public final class TaskContent {
   private TaskContent() {
   }

   public static boolean hasAnyContent(String condition, String conditionHtml, int requirementsCount) {
      return notBlank(condition) || notBlank(conditionHtml) || requirementsCount > 0;
   }

   private static boolean notBlank(String value) {
      return value != null && !value.trim().isEmpty();
   }
}
