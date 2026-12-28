package com.homework.plugin.mentor;

public final class OutputCapture {
   public static final int HEAD = 2000;
   public static final int TAIL = 1000;
   private final StringBuilder head = new StringBuilder();
   private final StringBuilder rest = new StringBuilder();
   private final int headLimit;
   private final int tailLimit;
   private long chars;
   private boolean headClosed;

   public OutputCapture() {
      this(2000, 1000);
   }

   public OutputCapture(int headLimit, int tailLimit) {
      this.headLimit = headLimit;
      this.tailLimit = tailLimit;
   }

   public synchronized void append(String text) {
      if (text != null && !text.isEmpty()) {
         this.chars = this.chars + text.length();
         int toHead = this.headClosed ? 0 : Math.min(this.headLimit - this.head.length(), text.length());
         if (toHead > 0 && toHead < text.length() && Character.isHighSurrogate(text.charAt(toHead - 1))) {
            toHead--;
         }

         if (toHead > 0) {
            this.head.append(text, 0, toHead);
         }

         if (toHead < text.length()) {
            this.headClosed = true;
            this.rest.append(text, toHead, text.length());
            if (this.rest.length() > 2 * this.tailLimit) {
               this.rest.delete(0, pairSafe(this.rest, this.rest.length() - this.tailLimit));
            }
         }
      }
   }

   public synchronized OutputCapture.Snapshot snapshot() {
      String tail = this.rest.length() > this.tailLimit ? this.rest.substring(pairSafe(this.rest, this.rest.length() - this.tailLimit)) : this.rest.toString();
      return new OutputCapture.Snapshot(this.head.toString(), tail, this.chars, this.chars > (long)this.head.length() + tail.length());
   }

   private static int pairSafe(CharSequence text, int start) {
      return start > 0 && start < text.length() && Character.isLowSurrogate(text.charAt(start)) ? start + 1 : start;
   }

   public record Snapshot(String head, String tail, long chars, boolean truncated) {
      public static final OutputCapture.Snapshot EMPTY = new OutputCapture.Snapshot("", "", 0L, false);
   }
}
