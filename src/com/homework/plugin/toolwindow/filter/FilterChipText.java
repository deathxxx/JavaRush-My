package com.homework.plugin.toolwindow.filter;

import java.awt.Font;
import java.awt.RenderingHints;

public final class FilterChipText {
   static final float SIZE = 13.0F;

   private FilterChipText() {
   }

   public static Font fontFrom(Font interfaceFont) {
      return interfaceFont.deriveFont(0, 13.0F);
   }

   public static Object textAntialiasing() {
      return RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB;
   }
}
