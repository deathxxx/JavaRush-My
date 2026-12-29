package com.homework.plugin.user.settings;

import com.homework.plugin.client.dto.user.LanguageInfo;
import java.util.List;

public final class LanguagePreference {
   private LanguagePreference() {
   }

   public static LanguageSettingsVariant forContentLanguage(LanguageInfo contentLanguage, List<LanguageSettingsVariant> available) {
      LanguageSettingsVariant wanted = matching(contentLanguage);
      return wanted != null && available != null && available.contains(wanted) ? wanted : LanguageSettingsVariant.ENGLISH;
   }

   public static LanguageSettingsVariant matching(LanguageInfo contentLanguage) {
      if (contentLanguage == null) {
         return null;
      }

      return switch (contentLanguage) {
         case RUSSIAN -> LanguageSettingsVariant.RUSSIAN;
         case UKRAINIAN -> LanguageSettingsVariant.UKRAINIAN;
         case GERMAN -> LanguageSettingsVariant.GERMAN;
         case SPANISH -> LanguageSettingsVariant.SPANISH;
         case FRENCH -> LanguageSettingsVariant.FRENCH;
         case ITALIAN -> LanguageSettingsVariant.ITALIAN;
         case POLISH -> LanguageSettingsVariant.POLISH;
         case PORTUGUESE -> LanguageSettingsVariant.PORTUGUESE;
         default -> null;
      };
   }
}
