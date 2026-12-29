package com.homework.plugin.mentor;

public final class LiveWrites {
   public static final long RUN_EVERY_MS = 1000L;
   public static final long QUIET_MS = 1000L;
   public static final long OUTPUT_EVERY_MS = 5000L;

   private LiveWrites() {
   }

   public static LiveWrites.Plan plan(boolean runDirty, boolean outputDirty, long now, long lastOutputWrite, long lastChange) {
      boolean output = outputDirty && (now - lastOutputWrite >= 5000L || now - lastChange >= 1000L);
      return new LiveWrites.Plan(runDirty, output, outputDirty && !output);
   }

   public static long delay(long now, long lastRunWrite) {
      return Math.max(0L, Math.min(1000L, lastRunWrite + 1000L - now));
   }

   public record Plan(boolean run, boolean output, boolean again) {
   }
}
