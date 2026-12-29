package com.homework.plugin.task;

import com.homework.plugin.client.dto.user.ProfessionInfo;

public final class SolutionFileName {
   private static final String MARATHON_DIRECTORY = "myproject/";
   private static final String[] PLAIN_MARKERS = new String[]{"python", "web", "csharp", "fullstack", "system"};

   private SolutionFileName() {
   }

   public static String forKey(String normalizedKey, ProfessionInfo profession) {
      if (normalizedKey != null && !normalizedKey.isBlank()) {
         for (String marker : PLAIN_MARKERS) {
            String tail = tailAfter(normalizedKey, marker);
            if (tail != null) {
               return tail;
            }
         }

         if (TaskKey.isSqlCourse(normalizedKey)) {
            String tail = tailAfter(normalizedKey, "sql");
            if (tail != null) {
               return tail;
            }
         }

         if (profession == ProfessionInfo.JAVA_25) {
            String tail = tailAfter(normalizedKey, "java");
            if (tail != null) {
               return tail;
            }
         }

         if (profession == ProfessionInfo.SWIFT) {
            String tail = tailAfter(normalizedKey, "swift");
            if (tail != null) {
               return tail;
            }
         }

         return profession == ProfessionInfo.JAVA_MARATHON ? "myproject/" : normalizedKey;
      } else {
         return normalizedKey;
      }
   }

   private static String tailAfter(String normalizedKey, String marker) {
      String separator = marker + ".";
      int at = normalizedKey.indexOf(separator);
      return at < 0 ? null : normalizedKey.substring(at + separator.length());
   }
}
