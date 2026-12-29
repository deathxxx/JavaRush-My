package com.homework.plugin.service.synchronizer;

import java.util.Objects;

public final class PremiumChange {
   private PremiumChange() {
   }

   public static boolean shouldForgetGames(String previous, String current) {
      return previous == null && current == null ? false : !Objects.equals(previous, current);
   }
}
