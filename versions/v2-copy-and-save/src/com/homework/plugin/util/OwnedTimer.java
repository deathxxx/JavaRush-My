package com.homework.plugin.util;

import java.util.concurrent.ScheduledFuture;
import java.util.function.Function;

public final class OwnedTimer<O> {
   private final Function<Runnable, ScheduledFuture<?>> schedule;
   private final Runnable tick;
   private volatile OwnedTimer.Running<O> running;

   public OwnedTimer(Function<Runnable, ScheduledFuture<?>> schedule, Runnable tick) {
      this.schedule = schedule;
      this.tick = tick;
   }

   public synchronized boolean start(O owner) {
      OwnedTimer.Running<O> current = this.running;
      if (current != null && current.owner() == owner && !current.timer().isDone()) {
         return false;
      }

      this.stop();
      this.running = new OwnedTimer.Running<>(owner, this.schedule.apply(this.tick));
      return true;
   }

   public synchronized void stop() {
      OwnedTimer.Running<O> current = this.running;
      if (current != null) {
         this.running = null;
         current.timer().cancel(false);
      }
   }

   public O owner() {
      OwnedTimer.Running<O> current = this.running;
      return current == null ? null : current.owner();
   }

   private record Running<O>(O owner, ScheduledFuture<?> timer) {
   }
}
