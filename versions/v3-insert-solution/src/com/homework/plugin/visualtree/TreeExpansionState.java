package com.homework.plugin.visualtree;

import java.util.ArrayList;
import java.util.List;

public final class TreeExpansionState {
   private static final char PATH_SEPARATOR = '|';
   private static final char SEGMENT_SEPARATOR = '/';
   private static final char ESCAPE = '\\';

   private TreeExpansionState() {
   }

   public static String encode(List<List<String>> paths) {
      if (paths != null && !paths.isEmpty()) {
         StringBuilder result = new StringBuilder();

         for (List<String> path : paths) {
            if (path != null && !path.isEmpty()) {
               if (result.length() > 0) {
                  result.append('|');
               }

               for (int i = 0; i < path.size(); i++) {
                  if (i > 0) {
                     result.append('/');
                  }

                  result.append(escape(path.get(i)));
               }
            }
         }

         return result.toString();
      } else {
         return "";
      }
   }

   public static List<List<String>> decode(String state) {
      List<List<String>> result = new ArrayList<>();
      if (state != null && !state.isBlank() && !isLegacyRowNumbers(state)) {
         for (String rawPath : splitUnescaped(state, '|')) {
            List<String> path = splitUnescaped(rawPath, '/');
            List<String> segments = new ArrayList<>();

            for (String segment : path) {
               segments.add(unescape(segment));
            }

            if (!segments.isEmpty()) {
               result.add(segments);
            }
         }

         return result;
      } else {
         return result;
      }
   }

   public static boolean isLegacyRowNumbers(String state) {
      if (state != null && !state.isBlank()) {
         for (int i = 0; i < state.length(); i++) {
            char c = state.charAt(i);
            if (c != ',' && !Character.isDigit(c)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static String escape(String segment) {
      if (segment == null) {
         return "";
      }

      StringBuilder escaped = new StringBuilder(segment.length());

      for (int i = 0; i < segment.length(); i++) {
         char c = segment.charAt(i);
         if (c == '\\' || c == '|' || c == '/') {
            escaped.append('\\');
         }

         escaped.append(c);
      }

      return escaped.toString();
   }

   private static String unescape(String segment) {
      StringBuilder plain = new StringBuilder(segment.length());
      boolean escaped = false;

      for (int i = 0; i < segment.length(); i++) {
         char c = segment.charAt(i);
         if (escaped) {
            plain.append(c);
            escaped = false;
         } else if (c == '\\') {
            escaped = true;
         } else {
            plain.append(c);
         }
      }

      return plain.toString();
   }

   private static List<String> splitUnescaped(String value, char separator) {
      List<String> parts = new ArrayList<>();
      StringBuilder current = new StringBuilder();
      boolean escaped = false;

      for (int i = 0; i < value.length(); i++) {
         char c = value.charAt(i);
         if (escaped) {
            current.append(c);
            escaped = false;
         } else if (c == '\\') {
            current.append(c);
            escaped = true;
         } else if (c == separator) {
            parts.add(current.toString());
            current.setLength(0);
         } else {
            current.append(c);
         }
      }

      parts.add(current.toString());
      parts.removeIf(String::isEmpty);
      return parts;
   }
}
