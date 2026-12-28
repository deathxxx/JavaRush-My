package com.homework.plugin.service.lang;

import com.homework.plugin.task.Task;
import com.intellij.openapi.progress.ProcessCanceledException;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class TaskOpenedHook {
   private TaskOpenedHook() {
   }

   public static boolean run(TaskOpenedHook.Hook hook, Task task, Logger log) {
      if (hook == null) {
         return true;
      }

      try {
         hook.apply(task);
         return true;
      } catch (ProcessCanceledException cancelled) {
         throw cancelled;
      } catch (Exception failure) {
         String message = "Language module failed after the files of " + keyOf(task) + " were ready; the task is opened anyway";
         log.log(Level.WARNING, message, failure);
         reportToPlatform(message, failure);
         return false;
      }
   }

   private static void reportToPlatform(String message, Exception failure) {
      try {
         com.intellij.openapi.diagnostic.Logger.getInstance(TaskOpenedHook.class).warn(message, failure);
      } catch (Throwable var3) {
      }
   }

   private static String keyOf(Task task) {
      return task == null ? "none" : task.getKey();
   }

   @FunctionalInterface
   public interface Hook {
      void apply(Task var1);
   }
}
