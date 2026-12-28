package com.homework.plugin.user.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public enum LanguageSettingsVariant implements UserSettingsVariant {
   ENGLISH("English", "en_US"),
   UKRAINIAN("Українська", "uk_UA"),
   RUSSIAN("Русский", "ru_RU"),
   GERMAN("Deutsch", "de_DE"),
   SPANISH("Español", "es_ES"),
   FRENCH("Français", "fr_FR"),
   ITALIAN("Italiano", "it_IT"),
   POLISH("Polski", "pl_PL"),
   PORTUGUESE("Português", "pt_PT");

   private final String name;
   private final String bundleTag;

   LanguageSettingsVariant(String name, String bundleTag) {
      this.name = name;
      this.bundleTag = bundleTag;
   }

   @Override
   public String getDisplayedName() {
      return this.name;
   }

   public String getBundleTag() {
      return this.bundleTag;
   }

   public static LanguageSettingsVariant[] getAvailableValues() {
      return availableWhen(tag -> LanguageSettingsVariant.class.getClassLoader().getResource("localization/messages_" + tag + ".properties") != null);
   }

   static LanguageSettingsVariant[] availableWhen(Predicate<String> hasDictionary) {
      List<LanguageSettingsVariant> available = new ArrayList<>();

      for (LanguageSettingsVariant variant : values()) {
         if (variant == ENGLISH || hasDictionary.test(variant.bundleTag)) {
            available.add(variant);
         }
      }

      return available.toArray(new LanguageSettingsVariant[0]);
   }
}
