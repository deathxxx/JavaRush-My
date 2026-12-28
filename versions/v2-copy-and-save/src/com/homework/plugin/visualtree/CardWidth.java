package com.homework.plugin.visualtree;

public final class CardWidth {
   static final int MIN = 230;
   static final int MAX = 520;
   static final int RIGHT_GAP = 8;
   static final int BADGE_OVERHANG = 6;

   private CardWidth() {
   }

   public static int ofRow(int treeWidth, int cardLeft) {
      int available = treeWidth - cardLeft - 8;
      return Math.max(230, Math.min(520, available));
   }

   public static int bodyOf(int rowWidth) {
      return rowWidth - 6;
   }
}
