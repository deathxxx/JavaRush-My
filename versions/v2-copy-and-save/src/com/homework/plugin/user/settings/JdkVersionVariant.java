package com.homework.plugin.user.settings;

import com.homework.plugin.service.LocalizationService;
import com.intellij.openapi.application.ApplicationManager;

public enum JdkVersionVariant implements UserSettingsVariant {
   JDK13("13 "),
   JDK17("17 ");

   private final String name;

   JdkVersionVariant(String name) {
      this.name = name;
   }

   @Override
   public String getDisplayedName() {
      return this.name + ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("settings.jdk.version");
   }
}
