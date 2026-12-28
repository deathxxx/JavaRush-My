package com.homework.plugin.task;

import com.homework.plugin.client.dto.PremiumRequired;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SubscriptionName {
   private static final Map<String, String> SPELLING = Map.of("SQL", "SQL", "CPP", "C++", "C_SHARP", "C#", "CHATGPT", "ChatGPT", "UNIV", "Univ", "PRO", "Pro");

   private SubscriptionName() {
   }

   public static String of(PremiumRequired premium) {
      return premium == null ? "" : of(premium.name());
   }

   public static String of(String constant) {
      if (constant != null && !constant.isBlank()) {
         if ("UNKNOWN".equals(constant)) {
            return "";
         }

         String rest = constant.startsWith("PREMIUM") ? constant.substring("PREMIUM".length()) : constant;
         if (rest.startsWith("_")) {
            rest = rest.substring(1);
         }

         StringBuilder out = new StringBuilder("Premium");

         for (String token : splitKeepingKnown(rest)) {
            if (!token.isEmpty()) {
               out.append(' ').append(SPELLING.getOrDefault(token, token.charAt(0) + token.substring(1).toLowerCase(Locale.ROOT)));
            }
         }

         return out.toString();
      } else {
         return "";
      }
   }

   private static List<String> splitKeepingKnown(String rest) {
      List<String> tokens = new ArrayList<>();
      String[] raw = rest.split("_");

      for (int i = 0; i < raw.length; i++) {
         if (i + 1 < raw.length && SPELLING.containsKey(raw[i] + "_" + raw[i + 1])) {
            tokens.add(raw[i] + "_" + raw[i + 1]);
            i++;
         } else {
            tokens.add(raw[i]);
         }
      }

      return tokens;
   }
}
