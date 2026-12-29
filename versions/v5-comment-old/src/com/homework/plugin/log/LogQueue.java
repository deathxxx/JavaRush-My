package com.homework.plugin.log;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class LogQueue<T> {
   private final int limit;
   private final Deque<T> items = new ArrayDeque<>();
   private int dropped;

   public LogQueue(int limit) {
      if (limit <= 0) {
         throw new IllegalArgumentException("limit must be positive");
      }

      this.limit = limit;
   }

   public synchronized boolean offer(T item) {
      if (item == null) {
         return false;
      } else if (this.items.size() >= this.limit) {
         this.dropped++;
         return false;
      } else {
         this.items.addLast(item);
         return true;
      }
   }

   public synchronized List<T> drain(int max) {
      List<T> batch = new ArrayList<>(Math.min(max, this.items.size()));

      while (batch.size() < max && !this.items.isEmpty()) {
         batch.add(this.items.pollFirst());
      }

      return batch;
   }

   public synchronized int takeDropped() {
      int wasDropped = this.dropped;
      this.dropped = 0;
      return wasDropped;
   }

   public synchronized int size() {
      return this.items.size();
   }
}
