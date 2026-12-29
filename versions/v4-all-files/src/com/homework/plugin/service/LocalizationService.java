package com.homework.plugin.service;

import com.homework.plugin.client.ServerEnum;
import com.homework.plugin.client.dto.user.LanguageInfo;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.user.settings.LanguagePreference;
import com.homework.plugin.user.settings.LanguageSettingsVariant;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public final class LocalizationService {
   private final ResourceBundle enMessages = ResourceBundle.getBundle("localization.messages", Locale.of("en", "US"));
   private final ResourceBundle ukMessages = ResourceBundle.getBundle("localization.messages", Locale.of("uk", "UA"));
   private final ResourceBundle ruMessages = ResourceBundle.getBundle("localization.messages", Locale.of("ru", "RU"));
   private final ResourceBundle deMessages = ResourceBundle.getBundle("localization.messages", Locale.of("de", "DE"));
   private final ResourceBundle esMessages = ResourceBundle.getBundle("localization.messages", Locale.of("es", "ES"));
   private final ResourceBundle frMessages = ResourceBundle.getBundle("localization.messages", Locale.of("fr", "FR"));
   private final ResourceBundle itMessages = ResourceBundle.getBundle("localization.messages", Locale.of("it", "IT"));
   private final ResourceBundle plMessages = ResourceBundle.getBundle("localization.messages", Locale.of("pl", "PL"));
   private final ResourceBundle ptMessages = ResourceBundle.getBundle("localization.messages", Locale.of("pt", "PT"));
   private LanguageSettingsVariant defaultLanguage = LanguageSettingsVariant.ENGLISH;

   public String getString(String key) {
      return this.getBundle().getString(key);
   }

   private ResourceBundle getBundle() {
      LanguageSettingsVariant interfaceLanguage = ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class))
         .getUserSettings()
         .getInterfaceLanguage();
      switch (interfaceLanguage) {
         case UKRAINIAN:
            return this.ukMessages;
         case RUSSIAN:
            return this.ruMessages;
         case GERMAN:
            return this.deMessages;
         case SPANISH:
            return this.esMessages;
         case FRENCH:
            return this.frMessages;
         case ITALIAN:
            return this.itMessages;
         case POLISH:
            return this.plMessages;
         case PORTUGUESE:
            return this.ptMessages;
         default:
            return this.enMessages;
      }
   }

   public void setDefaultLanguage() {
      UserSettingsService userSettingsService = (UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class);
      if (!userSettingsService.getUserSettings().isLanguageChosen()) {
         MeProfile meProfile = ((PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class)).getMeProfile();
         if (meProfile != null) {
            LanguageInfo contentLanguage = ServerEnum.orDefault(meProfile.contentLanguage, LanguageInfo.UNKNOWN);
            this.defaultLanguage = LanguagePreference.forContentLanguage(contentLanguage, List.of(LanguageSettingsVariant.getAvailableValues()));
            userSettingsService.setDefaultLanguage(this.defaultLanguage);
         }
      }
   }
}
