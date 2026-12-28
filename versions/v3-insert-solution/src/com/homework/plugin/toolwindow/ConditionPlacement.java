package com.homework.plugin.toolwindow;

public final class ConditionPlacement {
   public static final String MOVED_UP = "javarush.plugin.condition.movedUp.v1";

   private ConditionPlacement() {
   }

   public static boolean unsplits(boolean movedUp, boolean split) {
      return !movedUp && split;
   }
}
