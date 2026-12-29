package com.homework.plugin.service.lang;

public final class LanguageServiceCast {
   private LanguageServiceCast() {
   }

   public static <T> T asOrNull(Object value, Class<T> type) {
      if (value != null && type != null) {
         return type.isInstance(value) ? type.cast(value) : null;
      } else {
         return null;
      }
   }
}
