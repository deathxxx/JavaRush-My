package com.homework.plugin.client;

public final class ServerEnum {
   private ServerEnum() {
   }

   public static <T extends Enum<T>> T orDefault(T value, T fallback) {
      if (fallback == null) {
         throw new IllegalArgumentException("fallback must not be null");
      } else {
         return value == null ? fallback : value;
      }
   }
}
