package com.homework.plugin.util;

import java.util.concurrent.atomic.AtomicLong;

public final class BusyFlag {
   public static final long NOT_ACQUIRED = 0L;
   private final AtomicLong holder = new AtomicLong(0L);
   private final AtomicLong tickets = new AtomicLong(0L);

   public long tryAcquire() {
      long ticket = this.tickets.incrementAndGet();
      return this.holder.compareAndSet(0L, ticket) ? ticket : 0L;
   }

   public void release(long ticket) {
      if (ticket != 0L) {
         this.holder.compareAndSet(ticket, 0L);
      }
   }

   public boolean isBusy() {
      return this.holder.get() != 0L;
   }
}
