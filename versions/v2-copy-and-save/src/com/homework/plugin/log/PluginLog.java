package com.homework.plugin.log;

import com.intellij.openapi.application.ApplicationManager;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class PluginLog {
   private PluginLog() {
   }

   public static void severe(String message, Throwable failure) {
      write(Level.SEVERE, message, failure);
   }

   public static void warning(String message, Throwable failure) {
      write(Level.WARNING, message, failure);
   }

   private static void write(Level level, String message, Throwable failure) {
      try {
         Logger logger = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
         logger.log(level, message, failure);
      } catch (Throwable loggingFailed) {
         if (failure != null) {
            failure.printStackTrace();
         }
      }
   }
}
