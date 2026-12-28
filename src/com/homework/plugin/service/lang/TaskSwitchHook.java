package com.homework.plugin.service.lang;

import com.homework.plugin.task.Task;
import com.intellij.openapi.progress.ProcessCanceledException;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class TaskSwitchHook {
   private TaskSwitchHook() {
   }

   public static boolean run(TaskSwitchHook.Hook hook, Task previousTask, Task newTask, Logger log) {
      if (hook == null) {
         return true;
      }

      try {
         hook.apply(previousTask, newTask);
         return true;
      } catch (ProcessCanceledException cancelled) {
         throw cancelled;
      } catch (Exception failure) {
         String message = "Language module could not rearrange the project on task switch ("
            + keyOf(previousTask)
            + " -> "
            + keyOf(newTask)
            + "); the task is switched anyway";
         log.log(Level.WARNING, message, failure);
         reportToPlatform(message, failure);
         return false;
      }
   }

   private static void reportToPlatform(String message, Exception failure) {
      try {
         com.intellij.openapi.diagnostic.Logger.getInstance(TaskSwitchHook.class).warn(message, failure);
      } catch (Throwable var3) {
      }
   }

   private static String keyOf(Task task) {
      return task == null ? "none" : task.getKey();
   }

   @FunctionalInterface
   public interface Hook {
      void apply(Task var1, Task var2);
   }
}
