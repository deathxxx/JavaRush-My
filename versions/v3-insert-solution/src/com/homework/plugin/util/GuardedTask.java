package com.homework.plugin.util;

import com.intellij.openapi.application.ApplicationManager;
import java.util.function.Consumer;

public final class GuardedTask {
   private GuardedTask() {
   }

   public static boolean submit(Consumer<Runnable> submit, Runnable task, Runnable release) {
      try {
         submit.accept(task);
         return true;
      } catch (Throwable failure) {
         release.run();
         throw failure;
      }
   }

   public static boolean onEdt(Runnable task, GuardedTask.Release release) {
      return submit(
         runnable -> ApplicationManager.getApplication().invokeLater(runnable, PluginUnload.EXPIRED), task, () -> release.release(GuardedTask.Token.RELEASE)
      );
   }

   public static GuardedTask.Release release(Runnable release) {
      return token -> release.run();
   }

   @FunctionalInterface
   public interface Release {
      void release(GuardedTask.Token var1);
   }

   public enum Token {
      RELEASE;
   }
}
