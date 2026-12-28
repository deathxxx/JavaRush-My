package com.homework.plugin.user.settings;

public enum FontSettingsVariant implements UserSettingsVariant {
   DIALOG("Dialog"),
   TIMES_NEW_ROMAN("Times New Roman");

   private final String name;

   FontSettingsVariant(String name) {
      this.name = name;
   }

   @Override
   public String getDisplayedName() {
      return this.name;
   }
}
