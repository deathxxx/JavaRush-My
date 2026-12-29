package com.homework.plugin.util;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

public final class OneInQueue {
   private final AtomicBoolean queued = new AtomicBoolean();

   public boolean offer(Executor queue, Runnable work) {
      if (!this.queued.compareAndSet(false, true)) {
         return false;
      }

      try {
         queue.execute(() -> {
            try {
               work.run();
            } finally {
               this.queued.set(false);
            }
         });
         return true;
      } catch (RuntimeException rejected) {
         this.queued.set(false);
         return false;
      }
   }
}
