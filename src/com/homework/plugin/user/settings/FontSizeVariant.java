package com.homework.plugin.user.settings;

import com.homework.plugin.service.LocalizationService;
import com.intellij.openapi.application.ApplicationManager;

public enum FontSizeVariant implements UserSettingsVariant {
   DEFAULT("Default"),
   F_75("75 %"),
   F_125("125 %"),
   F_150("150 %"),
   F_175("175 %"),
   F_200("200 %");

   private final String name;

   FontSizeVariant(String name) {
      this.name = name;
   }

   @Override
   public String getDisplayedName() {
      return this == DEFAULT
         ? ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("settings.font.default")
         : this.name;
   }
}
