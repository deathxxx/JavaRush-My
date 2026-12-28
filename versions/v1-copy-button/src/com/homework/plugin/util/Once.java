package com.homework.plugin.util;

import java.util.concurrent.atomic.AtomicBoolean;

public final class Once {
   private Once() {
   }

   public static Runnable run(Runnable action) {
      AtomicBoolean done = new AtomicBoolean();
      return () -> {
         if (done.compareAndSet(false, true)) {
            action.run();
         }
      };
   }
}
