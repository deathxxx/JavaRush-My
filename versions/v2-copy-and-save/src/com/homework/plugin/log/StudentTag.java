package com.homework.plugin.log;

public final class StudentTag {
   public static final String ANONYMOUS = "-";

   private StudentTag() {
   }

   public static String prefix(String userId) {
      return "[user " + (userId != null && !userId.isBlank() ? userId.strip() : "-") + "] ";
   }
}
