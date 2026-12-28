package com.homework.plugin.popup.solved;

public final class SolvedPopupOnSwitch {
   private SolvedPopupOnSwitch() {
   }

   public static boolean closes(String popupTaskKey, String currentTaskKey) {
      return popupTaskKey != null && !popupTaskKey.equals(currentTaskKey);
   }
}
