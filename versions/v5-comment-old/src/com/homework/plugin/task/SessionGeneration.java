package com.homework.plugin.task;

import java.util.concurrent.atomic.AtomicLong;

public final class SessionGeneration {
   private final AtomicLong current = new AtomicLong();

   public long current() {
      return this.current.get();
   }

   public long invalidate() {
      return this.current.incrementAndGet();
   }

   public boolean stillWanted(long bornAt) {
      return this.current.get() == bornAt;
   }
}
