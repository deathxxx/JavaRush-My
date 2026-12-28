package com.homework.plugin.task;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

public final class RunJdk {
   private RunJdk() {
   }

   public static RunJdk.Reason reason(boolean hasJavaFiles, BooleanSupplier usableJdk, BooleanSupplier jdkNeeded) {
      if (hasJavaFiles && !usableJdk.getAsBoolean()) {
         return jdkNeeded.getAsBoolean() ? RunJdk.Reason.OFFER_JDK : RunJdk.Reason.NO_JDK_FOR_COURSE;
      } else {
         return RunJdk.Reason.NOT_JDK;
      }
   }

   public static boolean usable(boolean javaSdk, String home, Predicate<String> isDirectory) {
      return javaSdk && home != null && !home.isBlank() && isDirectory.test(home);
   }

   public enum Reason {
      NOT_JDK,
      OFFER_JDK,
      NO_JDK_FOR_COURSE;
   }
}
