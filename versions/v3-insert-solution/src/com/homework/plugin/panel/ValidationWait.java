package com.homework.plugin.panel;

public final class ValidationWait {
   public static final long OFFER_CANCEL_AFTER_MILLIS = 20000L;

   private ValidationWait() {
   }

   public static boolean shouldOfferCancel(long waitedMillis) {
      return waitedMillis >= 20000L;
   }

   public static boolean mayAnimate(boolean cancelledByStudent, boolean sameTaskOnScreen) {
      return !cancelledByStudent && sameTaskOnScreen;
   }
}
