package com.homework.plugin.util;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.util.Condition;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor.DiscardPolicy;

public final class PluginUnload {
   private static final List<Runnable> CLEANUPS = new ArrayList<>();
   private static volatile boolean unloading;
   public static final Condition<Object> EXPIRED = ignored -> unloading || ApplicationManager.getApplication().isDisposed();
   public static final ScheduledExecutorService DROPPED = dropped();

   private PluginUnload() {
   }

   public static boolean unloading() {
      return unloading;
   }

   private static ScheduledExecutorService dropped() {
      ScheduledThreadPoolExecutor none = new ScheduledThreadPoolExecutor(0, new DiscardPolicy());
      none.shutdown();
      return none;
   }

   public static Condition<Object> or(Condition<?> expired) {
      Condition<Object> own = (Condition<Object>)expired;
      return value -> unloading || own.value(value);
   }

   public static Runnable guard(Runnable task) {
      return () -> {
         if (!unloading) {
            task.run();
         }
      };
   }

   static void markUnloading() {
      unloading = true;
   }

   static void resetForTest() {
      unloading = false;
   }

   public static void onUnload(Runnable cleanup) {
      synchronized (CLEANUPS) {
         if (!unloading) {
            CLEANUPS.add(cleanup);
            return;
         }
      }

      runQuietly(cleanup);
   }

   public static <E extends ExecutorService> E track(E executor) {
      return track(executor, false);
   }

   public static <E extends ExecutorService> E trackDraining(E executor) {
      return track(executor, true);
   }

   private static <E extends ExecutorService> E track(E executor, boolean drain) {
      synchronized (CLEANUPS) {
         CLEANUPS.removeIf(cleanup -> cleanup instanceof PluginUnload.Stop stop && stop.executor.isShutdown());
      }

      onUnload(new PluginUnload.Stop(executor, drain));
      return executor;
   }

   private static void runQuietly(Runnable cleanup) {
      try {
         cleanup.run();
      } catch (Throwable var2) {
      }
   }

   public static List<Throwable> runAll() {
      List<Runnable> now;
      synchronized (CLEANUPS) {
         now = new ArrayList<>(CLEANUPS);
         CLEANUPS.clear();
      }

      List<Throwable> failures = new ArrayList<>();

      for (int i = now.size() - 1; i >= 0; i--) {
         try {
            now.get(i).run();
         } catch (Throwable failure) {
            failures.add(failure);
         }
      }

      return failures;
   }

   static int pending() {
      synchronized (CLEANUPS) {
         return CLEANUPS.size();
      }
   }

   private record Stop(ExecutorService executor, boolean drain) implements Runnable {
      @Override
      public void run() {
         if (this.drain) {
            this.executor.shutdown();
         } else {
            this.executor.shutdownNow();
         }
      }
   }
}
