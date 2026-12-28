package com.homework.plugin.ui;

public final class HtmlSafeText {
   private static final int MAX_ENTITY_NAME = 12;

   private HtmlSafeText() {
   }

   public static String escape(String raw) {
      if (raw != null && !raw.isEmpty() && needsWork(raw)) {
         StringBuilder out = new StringBuilder(raw.length() + 16);

         for (int i = 0; i < raw.length(); i++) {
            char symbol = raw.charAt(i);
            switch (symbol) {
               case '&':
                  out.append(startsEntity(raw, i) ? "&" : "&amp;");
                  break;
               case '<':
                  out.append("&lt;");
                  break;
               case '>':
                  out.append("&gt;");
                  break;
               default:
                  out.append(symbol);
            }
         }

         return out.toString();
      } else {
         return raw;
      }
   }

   private static boolean needsWork(String text) {
      for (int i = 0; i < text.length(); i++) {
         char symbol = text.charAt(i);
         if (symbol == '<' || symbol == '>' || symbol == '&') {
            return true;
         }
      }

      return false;
   }

   private static boolean startsEntity(String text, int ampersandAt) {
      int i = ampersandAt + 1;
      if (i >= text.length()) {
         return false;
      }

      boolean numeric = text.charAt(i) == '#';
      if (numeric) {
         i++;
         if (i < text.length() && (text.charAt(i) == 'x' || text.charAt(i) == 'X')) {
            i++;
         }
      }

      int start = i;
      int limit = Math.min(text.length(), start + 12);

      while (i < limit && isEntityChar(text.charAt(i), numeric)) {
         i++;
      }

      return i > start && i < text.length() && text.charAt(i) == ';';
   }

   private static boolean isEntityChar(char symbol, boolean numeric) {
      return numeric
         ? symbol >= '0' && symbol <= '9' || symbol >= 'a' && symbol <= 'f' || symbol >= 'A' && symbol <= 'F'
         : symbol >= 'a' && symbol <= 'z' || symbol >= 'A' && symbol <= 'Z' || symbol >= '0' && symbol <= '9';
   }
}
