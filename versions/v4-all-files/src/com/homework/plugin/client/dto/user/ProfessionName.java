package com.homework.plugin.client.dto.user;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.regex.Pattern;

public final class ProfessionName {
   private static final Pattern FORM = Pattern.compile("[A-Z0-9_]+");
   private static final ObjectMapper CONSTANTS = new ObjectMapper().configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true);

   private ProfessionName() {
   }

   public static String of(MeProfile profile) {
      String name = asSent(profile);
      return "UNKNOWN".equals(name) ? null : name;
   }

   public static String asSent(MeProfile profile) {
      if (profile == null) {
         return null;
      }

      if (profile.profession != null) {
         return profile.profession.name();
      }

      String raw = profile.professionServerName;
      return raw != null && FORM.matcher(raw).matches() ? raw : null;
   }

   static ProfessionInfo constantOf(String raw) {
      if (raw == null) {
         return null;
      }

      try {
         return (ProfessionInfo)CONSTANTS.convertValue(raw, ProfessionInfo.class);
      } catch (IllegalArgumentException notAConstant) {
         return null;
      }
   }
}
