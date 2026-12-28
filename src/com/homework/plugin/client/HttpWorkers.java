package com.homework.plugin.client;

import com.homework.plugin.util.PluginUnload;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public final class HttpWorkers {
   public static final String NAME_PREFIX = "JavaRush-http-";

   private HttpWorkers() {
   }

   public static ExecutorService create() {
      AtomicInteger number = new AtomicInteger();
      ThreadFactory factory = runnable -> {
         Thread thread = new Thread(runnable, "JavaRush-http-" + number.incrementAndGet());
         thread.setDaemon(true);
         return thread;
      };
      return PluginUnload.track(Executors.newCachedThreadPool(factory));
   }
}
