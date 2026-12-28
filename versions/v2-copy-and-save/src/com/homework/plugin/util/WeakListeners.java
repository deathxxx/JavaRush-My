package com.homework.plugin.util;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

public final class WeakListeners<T> {
   private final List<WeakReference<T>> listeners = new ArrayList<>();

   public void add(T listener) {
      if (listener != null) {
         synchronized (this.listeners) {
            this.listeners.add(new WeakReference<>(listener));
         }
      }
   }

   public void forEach(Consumer<T> action) {
      List<T> alive = this.collectAlive();
      alive.forEach(action);
   }

   public int size() {
      return this.collectAlive().size();
   }

   private List<T> collectAlive() {
      List<T> alive = new ArrayList<>();
      synchronized (this.listeners) {
         Iterator<WeakReference<T>> iterator = this.listeners.iterator();

         while (iterator.hasNext()) {
            T listener = iterator.next().get();
            if (listener == null) {
               iterator.remove();
            } else {
               alive.add(listener);
            }
         }

         return alive;
      }
   }
}
