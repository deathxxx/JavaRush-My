package com.homework.plugin.util;

import com.intellij.openapi.progress.ProcessCanceledException;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class Failures {
   private Failures() {
   }

   public static void logUnlessCancelled(Logger log, String message, Exception failure) {
      if (failure instanceof ProcessCanceledException cancelled) {
         throw cancelled;
      } else {
         log.log(Level.SEVERE, message, failure);
      }
   }
}
