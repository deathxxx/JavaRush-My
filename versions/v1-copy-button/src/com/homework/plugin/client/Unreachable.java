package com.homework.plugin.client;

import java.io.IOException;

public final class Unreachable {
   private Unreachable() {
   }

   public static boolean looksLikeConnectionFailure(Throwable failure) {
      for (Throwable current = failure; current != null; current = current.getCause()) {
         if (current instanceof IOException || current instanceof InterruptedException) {
            return true;
         }

         if (current.getCause() == current) {
            break;
         }
      }

      return false;
   }
}
