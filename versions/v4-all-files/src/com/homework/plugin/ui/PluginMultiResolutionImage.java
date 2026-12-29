package com.homework.plugin.ui;

import com.intellij.ui.JBColor;
import java.awt.Image;
import java.awt.image.BaseMultiResolutionImage;
import java.util.List;

public class PluginMultiResolutionImage extends BaseMultiResolutionImage {
   private final int baseIndex;
   private final BaseMultiResolutionImage defaultImg;
   private final BaseMultiResolutionImage darkImg;

   public PluginMultiResolutionImage(int baseIndex, BaseMultiResolutionImage defaultImg, BaseMultiResolutionImage darkImg) {
      super(baseIndex, defaultImg.getResolutionVariants().toArray(new Image[0]));
      this.baseIndex = baseIndex;
      this.defaultImg = defaultImg;
      this.darkImg = darkImg;
   }

   public BaseMultiResolutionImage getDefaultImg() {
      return this.defaultImg;
   }

   public BaseMultiResolutionImage getDarkImg() {
      return this.darkImg;
   }

   @Override
   public Image getResolutionVariant(double destImageWidth, double destImageHeight) {
      return this.getBaseMultiResolutionImage().getResolutionVariant(destImageWidth, destImageHeight);
   }

   @Override
   public List<Image> getResolutionVariants() {
      return this.getBaseMultiResolutionImage().getResolutionVariants();
   }

   @Override
   protected Image getBaseImage() {
      return this.getBaseMultiResolutionImage().getResolutionVariants().get(this.baseIndex);
   }

   public BaseMultiResolutionImage getBaseMultiResolutionImage() {
      return JBColor.isBright() ? this.defaultImg : this.darkImg;
   }
}
