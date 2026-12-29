package com.homework.plugin.task;

import java.util.function.Supplier;

public final class SharedTaskKey {
   private final Supplier<String> reader;
   private boolean read;
   private String value;
   private String discarded;

   public SharedTaskKey(Supplier<String> reader) {
      this.reader = reader;
   }

   public synchronized String peek() {
      if (!this.read) {
         this.read = true;
         String raw = this.reader.get();
         this.value = raw != null && !raw.isBlank() ? raw.strip() : null;
      }

      return this.value;
   }

   public synchronized String take() {
      String taken = this.peek();
      this.value = null;
      this.discarded = null;
      return taken;
   }

   public synchronized void takeIf(String chosen) {
      if (chosen != null && this.value != null && chosen.equals(this.value)) {
         this.value = null;
      }

      if (chosen != null && chosen.equals(this.discarded)) {
         this.discarded = null;
      }
   }

   public synchronized void discardIf(String chosen) {
      if (chosen != null && this.value != null && chosen.equals(this.value)) {
         this.discarded = this.value;
         this.value = null;
      }
   }

   public synchronized void undoDiscard() {
      if (this.discarded != null && this.value == null) {
         this.value = this.discarded;
      }

      this.discarded = null;
   }

   public synchronized void reset() {
      this.read = false;
      this.value = null;
      this.discarded = null;
   }

   public static boolean defersToPanel(String shared, String ours) {
      return shared != null && !shared.isBlank() ? ours == null || !shared.strip().equals(ours.strip()) : false;
   }
}
