package com.homework.plugin.task;

import com.homework.plugin.util.BusyFlag;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class OneRunPerTask {
   public static final long KILL_AFTER_MILLIS = 10000L;

   private OneRunPerTask() {
   }

   public static OneRunPerTask.Step decide(boolean previousAlive, boolean previousRestarting, boolean starting) {
      if (!starting && (!previousAlive || !previousRestarting)) {
         return previousAlive ? OneRunPerTask.Step.ASK : OneRunPerTask.Step.START;
      } else {
         return OneRunPerTask.Step.IGNORE;
      }
   }

   public static String key(String title, String workDir) {
      return title + "\n" + workDir;
   }

   public static final class Restart {
      private final AtomicBoolean claimed = new AtomicBoolean();

      public boolean claim() {
         return this.claimed.compareAndSet(false, true);
      }
   }

   public static final class Starts {
      private final Map<String, BusyFlag> flags = new ConcurrentHashMap<>();

      public boolean busy(String key) {
         BusyFlag flag = this.flags.get(key);
         return flag != null && flag.isBusy();
      }

      public boolean launch(String key, Consumer<Runnable> start) {
         BusyFlag flag = this.flags.computeIfAbsent(key, ignored -> new BusyFlag());
         long ticket = flag.tryAcquire();
         if (ticket == 0L) {
            return false;
         }

         Runnable done = () -> flag.release(ticket);
         boolean handedOver = false;

         try {
            start.accept(done);
            handedOver = true;
         } finally {
            if (!handedOver) {
               done.run();
            }
         }

         return true;
      }
   }

   public enum Step {
      START,
      ASK,
      IGNORE;
   }

   public static final class Tabs<T> {
      private final Map<String, T> tabs = new ConcurrentHashMap<>();

      public T get(String key) {
         return this.tabs.get(key);
      }

      public Runnable remember(String key, T tab) {
         this.tabs.put(key, tab);
         return () -> this.tabs.remove(key, tab);
      }

      public boolean isCurrent(String key, T tab) {
         return tab != null && this.tabs.get(key) == tab;
      }
   }
}
