package com.homework.plugin.client;

public enum SessionVerdict {
   ALIVE,
   DEAD,
   UNREADABLE;

   public static SessionVerdict of(int statusCode, String body) {
      if (statusCode != 200) {
         return UNREADABLE;
      }

      if (body == null) {
         return DEAD;
      }

      String trimmed = body.trim();
      return !trimmed.isEmpty() && !"null".equals(trimmed) && !"{}".equals(trimmed) ? ALIVE : DEAD;
   }
}
