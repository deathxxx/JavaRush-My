package com.homework.plugin.visualtree;

import java.util.Objects;
import java.util.function.Supplier;

public final class LevelNodeLabel {
   public static final String LOCK = "\ud83d\udd12 ";

   private LevelNodeLabel() {
   }

   public static String text(String baseTitle, LevelNodeLabel.State state, String suffix) {
      String base = baseTitle == null ? "" : baseTitle;
      if (state == null || state == LevelNodeLabel.State.NONE) {
         return base;
      } else {
         return suffix != null && !suffix.isBlank() ? base + " — " + suffix : base;
      }
   }

   public static String textKey(LevelNodeLabel.State state) {
      if (state == null) {
         return null;
      }

      return switch (state) {
         case NONE -> null;
         case LOADING -> "tasks.level.loading";
         case FAILED -> "tasks.level.failed";
      };
   }

   public static String withProgress(String baseTitle, int solved, int total) {
      String base = baseTitle == null ? "" : baseTitle;
      if (total <= 0) {
         return base;
      }

      int done = Math.max(0, Math.min(solved, total));
      return base + " (" + done + "/" + total + ")";
   }

   public static String withLock(String baseTitle, boolean locked) {
      String base = baseTitle == null ? "" : baseTitle;
      return locked ? "\ud83d\udd12 " + base : base;
   }

   public static String baseTitle(Integer levelNumber, String levelTitle) {
      return levelNumber + ". " + (levelTitle == null ? "" : levelTitle);
   }

   public static boolean relabel(Supplier<String> label, Runnable update) {
      String before = label.get();
      update.run();
      return !Objects.equals(before, label.get());
   }

   public enum State {
      NONE,
      LOADING,
      FAILED;
   }
}
