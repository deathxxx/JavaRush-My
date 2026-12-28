package com.homework.plugin.util;

import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class SafeCallback {
   private SafeCallback() {
   }

   public static <T> BiConsumer<T, Throwable> guarded(String what, Logger log, BiConsumer<T, Throwable> body) {
      return (value, throwable) -> {
         try {
            body.accept(value, throwable);
         } catch (Throwable failure) {
            log.log(Level.SEVERE, "Unhandled failure in async handler: " + what, failure);
         }
      };
   }
}
