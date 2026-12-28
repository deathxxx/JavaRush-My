package com.homework.plugin.service.lang;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class TaskPathRule {
   private static final Set<String> RESERVED;
   private static final String FORBIDDEN_ON_WINDOWS = ":*?\"<>|";
   static final int LONGEST_NAME = 255;

   private TaskPathRule() {
   }

   public static boolean leavesFolder(String raw) {
      if (raw != null && !raw.isEmpty()) {
         String path = raw.replace('\\', '/');
         if (path.startsWith("/")) {
            return true;
         }

         if (path.length() >= 2 && path.charAt(1) == ':' && isAsciiLetter(path.charAt(0))) {
            return true;
         }

         for (String segment : path.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean notCreatableOnWindows(String segment) {
      if (segment != null && !segment.isEmpty()) {
         for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            if (c < ' ' || c == 127 || ":*?\"<>|".indexOf(c) >= 0) {
               return true;
            }
         }

         char last = segment.charAt(segment.length() - 1);
         if (last != '.' && last != ' ') {
            int dot = segment.indexOf(46);
            String base = (dot < 0 ? segment : segment.substring(0, dot)).stripTrailing();
            return RESERVED.contains(base.toUpperCase(Locale.ROOT));
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static boolean tooLong(String segment, boolean windows) {
      return windows ? segment.length() > 255 : segment.getBytes(StandardCharsets.UTF_8).length > 255;
   }

   private static boolean isAsciiLetter(char c) {
      return c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z';
   }

   static {
      HashSet<String> reserved = new HashSet<>(Set.of("CON", "PRN", "AUX", "NUL"));

      for (String digit : new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "¹", "²", "³"}) {
         reserved.add("COM" + digit);
         reserved.add("LPT" + digit);
      }

      RESERVED = Set.copyOf(reserved);
   }
}
