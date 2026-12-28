package com.homework.plugin.ui;

import java.awt.image.BufferedImage;

public final class LockedImage {
   private static final double LIGHTEN = 0.36;
   private static final double TONE_RED = 0.94;
   private static final double TONE_GREEN = 0.99;
   private static final double TONE_BLUE = 1.07;

   private LockedImage() {
   }

   public static BufferedImage of(BufferedImage source) {
      if (source == null) {
         return null;
      }

      int width = source.getWidth();
      int height = source.getHeight();
      if (width > 0 && height > 0) {
         BufferedImage result = new BufferedImage(width, height, 2);

         for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
               result.setRGB(x, y, locked(source.getRGB(x, y)));
            }
         }

         return result;
      } else {
         return null;
      }
   }

   public static int locked(int argb) {
      int alpha = argb >>> 24 & 0xFF;
      int red = argb >> 16 & 0xFF;
      int green = argb >> 8 & 0xFF;
      int blue = argb & 0xFF;
      double luminance = 0.299 * red + 0.587 * green + 0.114 * blue;
      double lightened = luminance + (255.0 - luminance) * 0.36;
      int grayRed = clamp(lightened * 0.94);
      int grayGreen = clamp(lightened * 0.99);
      int grayBlue = clamp(lightened * 1.07);
      return alpha << 24 | grayRed << 16 | grayGreen << 8 | grayBlue;
   }

   private static int clamp(double value) {
      long rounded = Math.round(value);
      if (rounded > 255L) {
         return 255;
      } else {
         return rounded < 0L ? 0 : (int)rounded;
      }
   }
}
