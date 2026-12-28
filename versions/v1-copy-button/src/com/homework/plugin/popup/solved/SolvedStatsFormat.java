package com.homework.plugin.popup.solved;

public final class SolvedStatsFormat {
   public static final String NO_VALUE = "—";

   private SolvedStatsFormat() {
   }

   public static String count(Integer value) {
      return value == null ? "—" : Integer.toString(value);
   }

   public static String percent(Integer value) {
      return value == null ? "—" : value + "%";
   }

   public static String average(Double value) {
      return value == null ? "—" : Double.toString(value);
   }
}
