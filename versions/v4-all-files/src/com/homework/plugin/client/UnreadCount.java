package com.homework.plugin.client;

import java.util.OptionalInt;

public final class UnreadCount {
   private UnreadCount() {
   }

   public static OptionalInt parse(int statusCode, String body) {
      if (statusCode == 200 && body != null) {
         String trimmed = body.trim();
         if (trimmed.isEmpty()) {
            return OptionalInt.empty();
         }

         try {
            int value = Integer.parseInt(trimmed);
            return value < 0 ? OptionalInt.empty() : OptionalInt.of(value);
         } catch (NumberFormatException notANumber) {
            return OptionalInt.empty();
         }
      } else {
         return OptionalInt.empty();
      }
   }
}
