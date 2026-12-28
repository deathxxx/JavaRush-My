package com.homework.plugin.client.dto.user;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.regex.Pattern;

public final class PremiumStatusName {
   private static final Pattern FORM = Pattern.compile("[A-Z][A-Z0-9_]*");
   private static final ObjectMapper CONSTANTS = new ObjectMapper().configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true);

   private PremiumStatusName() {
   }

   public static String asSent(MeProfile profile) {
      if (profile == null) {
         return null;
      }

      if (profile.premiumStatus != null) {
         return profile.premiumStatus.name();
      }

      String raw = profile.premiumStatusServerName;
      return raw != null && FORM.matcher(raw).matches() ? raw : null;
   }

   public static boolean paidByName(String name) {
      return name != null && name.contains("PREMIUM");
   }

   static MePremiumStatus constantOf(String raw) {
      if (raw == null) {
         return null;
      }

      try {
         return (MePremiumStatus)CONSTANTS.convertValue(raw, MePremiumStatus.class);
      } catch (IllegalArgumentException notAConstant) {
         return null;
      }
   }
}
