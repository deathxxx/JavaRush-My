package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.util.Failures;
import com.intellij.execution.ExecutionListener;
import com.intellij.execution.Location;
import com.intellij.execution.application.ApplicationConfiguration;
import com.intellij.execution.runners.ExecutionEnvironment;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

public final class JavaTaskOnlyLaunch implements ExecutionListener {
   static final Key<String> FILE = Key.create("javarush.task-only-build.launch-file");

   public void processStartScheduled(@NotNull String executorId, @NotNull ExecutionEnvironment env) {
      try {
         if (!(env.getRunProfile() instanceof ApplicationConfiguration configuration)) {
            return;
         }

         configuration.putUserData(FILE, null);
         String file = launchFile(env.getDataContext());
         if (file == null) {
            file = (String)env.getUserData(FILE);
         }

         env.putUserData(FILE, file);
         configuration.putUserData(FILE, file);
      } catch (Exception e) {
         Failures.logUnlessCancelled(
            ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger(), "Launch file of the run is not recorded", e
         );
      }
   }

   public void processStarting(@NotNull String executorId, @NotNull ExecutionEnvironment env) {
      if (env.getRunProfile() instanceof ApplicationConfiguration configuration) {
         configuration.putUserData(FILE, (String)env.getUserData(FILE));
      }
   }

   static String of(ApplicationConfiguration configuration) {
      return configuration == null ? null : (String)configuration.getUserData(FILE);
   }

   private static String launchFile(DataContext context) {
      return context == null ? null : (String)ReadAction.compute(() -> {
         Location<?> location = (Location<?>)Location.DATA_KEY.getData(context);
         VirtualFile file = location == null ? null : location.getVirtualFile();
         if (file == null) {
            file = (VirtualFile)CommonDataKeys.VIRTUAL_FILE.getData(context);
         }

         return file != null && !file.isDirectory() ? file.getPath() : null;
      });
   }
}
