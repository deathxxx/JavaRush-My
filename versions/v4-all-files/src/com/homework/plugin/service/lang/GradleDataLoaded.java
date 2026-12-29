package com.homework.plugin.service.lang;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class GradleDataLoaded {
   private final AtomicBoolean asked = new AtomicBoolean();
   private final AtomicBoolean loaded = new AtomicBoolean();

   public boolean loaded(Consumer<Runnable> whenInitialized, Runnable onLoaded) {
      if (this.asked.compareAndSet(false, true)) {
         whenInitialized.accept(() -> {
            this.loaded.set(true);
            onLoaded.run();
         });
      }

      return this.loaded.get();
   }
}
