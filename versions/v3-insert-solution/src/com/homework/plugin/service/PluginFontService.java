package com.homework.plugin.service;

import com.homework.plugin.user.settings.FontSizeVariant;
import com.intellij.openapi.application.ApplicationManager;

public final class PluginFontService {
   private static final float DEFAULT_CONDITION_FONT_SIZE = 13.0F;
   private static final float DEFAULT_CONDITION_TITLE_FONT_SIZE = 15.0F;
   private static final int DEFAULT_CONDITION_LINE_HEIGHT = 20;

   public float getConditionTitleFontSize() {
      return 15.0F
         * this.getMultiplicationCoefficient(
            ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().getConditionFontSize()
         );
   }

   public float getConditionFontSize() {
      return 13.0F
         * this.getMultiplicationCoefficient(
            ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().getConditionFontSize()
         );
   }

   public int getConditionLineHeight() {
      return (int)(
         20.0F
            * this.getMultiplicationCoefficient(
               ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().getConditionFontSize()
            )
      );
   }

   private float getMultiplicationCoefficient(FontSizeVariant fontSizeVariant) {
      switch (fontSizeVariant) {
         case F_75:
            return 0.75F;
         case DEFAULT:
            return 1.0F;
         case F_125:
            return 1.25F;
         case F_150:
            return 1.5F;
         case F_175:
            return 1.75F;
         case F_200:
            return 2.0F;
         default:
            return 1.0F;
      }
   }
}
