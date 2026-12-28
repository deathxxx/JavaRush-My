package com.homework.plugin.service.shared;

import java.util.LinkedHashMap;
import java.util.Map;

public final class StudentSwitch {
   private StudentSwitch() {
   }

   public static boolean isAnotherStudent(String previousUserId, String newUserId) {
      if (previousUserId == null || previousUserId.isBlank()) {
         return false;
      } else {
         return newUserId != null && !newUserId.isBlank() ? !previousUserId.trim().equals(newUserId.trim()) : false;
      }
   }

   public static Map<String, String> fieldsToClear() {
      Map<String, String> fields = new LinkedHashMap<>();
      fields.put("currentTaskKey", null);
      fields.put("currentTaskDir", null);
      fields.put("projectRoot", null);
      return fields;
   }
}
