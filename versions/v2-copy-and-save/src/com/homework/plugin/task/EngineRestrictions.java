package com.homework.plugin.task;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class EngineRestrictions {
   private static final String GAMES = "games";

   private EngineRestrictions() {
   }

   public static boolean apply(String packageName, BooleanSupplier inCourseProject) {
      return hasGamesSegment(packageName) && inCourseProject.getAsBoolean();
   }

   public static boolean oncePerPass(Supplier<Boolean> remembered, Consumer<Boolean> remember, BooleanSupplier ask) {
      Boolean known = remembered.get();
      if (known == null) {
         known = ask.getAsBoolean();
         remember.accept(known);
      }

      return known;
   }

   static boolean hasGamesSegment(String packageName) {
      if (packageName == null) {
         return false;
      }

      int from = 0;

      while (true) {
         int at = packageName.indexOf("games", from);
         if (at < 0) {
            return false;
         }

         int end = at + "games".length();
         boolean startsSegment = at == 0 || packageName.charAt(at - 1) == '.';
         boolean endsSegment = end == packageName.length() || packageName.charAt(end) == '.';
         if (startsSegment && endsSegment) {
            return true;
         }

         from = at + 1;
      }
   }
}
