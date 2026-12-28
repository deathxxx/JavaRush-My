package com.homework.plugin.northpanel;

public final class NorthPanelRebuild {
   private NorthPanelRebuild() {
   }

   public static boolean shouldRebuild(int componentCount, boolean displayable) {
      return componentCount > 0 && displayable;
   }
}
