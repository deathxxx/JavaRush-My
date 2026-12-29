package com.homework.plugin.util;

import com.intellij.openapi.application.Application;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.WriteIntentReadAction;
import java.util.function.Supplier;

public final class WriteIntent {
   private WriteIntent() {
   }

   public static <T> T compute(Supplier<T> work) {
      Application application = ApplicationManager.getApplication();
      return (T)(needed(application.isDispatchThread(), application.isReadAccessAllowed()) ? WriteIntentReadAction.compute(work::get) : work.get());
   }

   public static void run(Runnable work) {
      compute(() -> {
         work.run();
         return null;
      });
   }

   public static boolean needed(boolean edt, boolean readAccess) {
      return edt && !readAccess;
   }
}
