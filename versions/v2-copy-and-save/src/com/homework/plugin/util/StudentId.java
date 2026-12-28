package com.homework.plugin.util;

public final class StudentId {
   private static final String VALUE_OF_NULL = "null";

   private StudentId() {
   }

   public static boolean isKnown(String value) {
      return normalize(value) != null;
   }

   public static String normalize(String value) {
      if (value == null) {
         return null;
      }

      String trimmed = value.trim();
      return !trimmed.isEmpty() && !"null".equalsIgnoreCase(trimmed) ? trimmed : null;
   }

   public static String fromServer(Integer id) {
      return id == null ? null : String.valueOf(id);
   }
}
