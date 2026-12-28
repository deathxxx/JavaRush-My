package com.homework.plugin.visualtree;

public final class ExpansionSave {
   private ExpansionSave() {
   }

   public static boolean allowed(String studentId) {
      return studentId != null && !studentId.isBlank() ? !"null".equalsIgnoreCase(studentId.trim()) : false;
   }
}
