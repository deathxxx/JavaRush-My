package com.homework.plugin.task;

import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PartKey {
   private static final Pattern PART = Pattern.compile("(.*)\\.(big|part)([0-9]{2})");

   private PartKey() {
   }

   public static boolean isPart(String key) {
      return key != null && PART.matcher(key).matches();
   }

   public static String withoutSuffix(String key) {
      if (key == null) {
         return null;
      }

      Matcher matcher = PART.matcher(key);
      return matcher.matches() ? matcher.group(1) : key;
   }

   public static OptionalInt number(String key) {
      if (key == null) {
         return OptionalInt.empty();
      }

      Matcher matcher = PART.matcher(key);
      return matcher.matches() ? OptionalInt.of(Integer.parseInt(matcher.group(3))) : OptionalInt.empty();
   }

   public static String withNumber(String key, int number) {
      if (key != null && number >= 1 && number <= 99) {
         Matcher matcher = PART.matcher(key);
         return matcher.matches() ? String.format("%s.%s%02d", matcher.group(1), matcher.group(2), number) : null;
      } else {
         return null;
      }
   }
}
