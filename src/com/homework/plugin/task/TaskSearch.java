package com.homework.plugin.task;

import java.util.Locale;

public final class TaskSearch {
   private TaskSearch() {
   }

   public static boolean matches(String title, String key, String query) {
      return matchesPrepared(title, key, prepare(query));
   }

   public static String prepare(String query) {
      if (query == null) {
         return null;
      }

      String needle = query.trim().toLowerCase(Locale.ROOT);
      return needle.isEmpty() ? null : needle;
   }

   public static boolean matchesPrepared(String title, String key, String preparedNeedle) {
      return preparedNeedle == null ? true : contains(title, preparedNeedle) || contains(key, preparedNeedle);
   }

   private static boolean contains(String haystack, String loweredNeedle) {
      return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(loweredNeedle);
   }
}
