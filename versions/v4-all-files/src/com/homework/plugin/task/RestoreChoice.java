package com.homework.plugin.task;

public final class RestoreChoice {
   public static final String PROPERTY = "javarush.plugin.restore-two-steps";
   public static final int REPAIR_BUTTON = 0;
   public static final int REBUILD_BUTTON = 1;
   public static final int CANCEL_BUTTON = 2;
   public static final int LEGACY_YES = 0;

   private RestoreChoice() {
   }

   public static boolean enabled(String rawValue) {
      return rawValue == null || !"false".equalsIgnoreCase(rawValue.trim());
   }

   public static boolean enabled() {
      return enabled(System.getProperty("javarush.plugin.restore-two-steps"));
   }

   public static RestoreChoice.Mode choose(boolean twoSteps, int answer) {
      if (!twoSteps) {
         return answer == 0 ? RestoreChoice.Mode.DELETE : RestoreChoice.Mode.NONE;
      }

      return switch (answer) {
         case 0 -> RestoreChoice.Mode.REPAIR;
         case 1 -> RestoreChoice.Mode.REBUILD;
         default -> RestoreChoice.Mode.NONE;
      };
   }

   public enum Mode {
      NONE,
      REPAIR,
      REBUILD,
      DELETE;
   }
}
