package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.task.RunRoute;
import com.homework.plugin.task.TaskOnlyBuild;
import com.intellij.execution.RunConfigurationExtension;
import com.intellij.execution.application.ApplicationConfiguration;
import com.intellij.execution.configurations.JavaParameters;
import com.intellij.execution.configurations.JavaRunConfigurationModule;
import com.intellij.execution.configurations.RunConfigurationBase;
import com.intellij.execution.configurations.RunnerSettings;
import com.intellij.execution.scratch.JavaScratchConfiguration;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.Project;
import java.nio.file.Path;
import java.util.logging.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JavaTaskOnlyWorkingDir extends RunConfigurationExtension {
   public boolean isApplicableFor(@NotNull RunConfigurationBase<?> configuration) {
      return configuration instanceof ApplicationConfiguration && !(configuration instanceof JavaScratchConfiguration);
   }

   public <T extends RunConfigurationBase<?>> void updateJavaParameters(
      @NotNull T configuration, @NotNull JavaParameters params, @Nullable RunnerSettings runnerSettings
   ) {
      try {
         Path folder = folder(configuration);
         if (folder != null) {
            params.setWorkingDirectory(folder.toFile());
         }
      } catch (ProcessCanceledException e) {
         throw e;
      } catch (RuntimeException | LinkageError e) {
         log("Working directory of the task is not set; the project root stays", e);
      }
   }

   private static Path folder(RunConfigurationBase<?> configuration) {
      if (configuration instanceof ApplicationConfiguration application
         && !(application instanceof JavaScratchConfiguration)
         && TaskOnlyBuild.enabled(System.getProperty("javarush.plugin.task-only-build"))) {
         Project project = application.getProject();
         if (!project.isDisposed()
            && !DumbService.isDumb(project)
            && project == ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject()
            && TaskOnlyBuild.defaultWorkingDirectory(application.getWorkingDirectory(), project.getBasePath())) {
            Module module = ((JavaRunConfigurationModule)application.getConfigurationModule()).getModule();
            String main = application.getMainClassName();
            if (module != null && main != null && !main.isBlank()) {
               String launch = JavaTaskOnlyLaunch.of(application);
               JavaTaskOnlyBuild.Located located = (JavaTaskOnlyBuild.Located)ReadAction.compute(
                  () -> !project.isDisposed() && !module.isDisposed() ? JavaTaskOnlyBuild.locate(project, module, main, launch) : null
               );
               if (located == null) {
                  return null;
               }

               String normalizedKey = located.folder().equals(located.currentFolder()) && located.current() != null
                  ? located.current().getNormalizedKey()
                  : located.folder().replace('/', '.');
               return RunRoute.of(normalizedKey, PluginPlatform.INTELLIJ) != RunRoute.Exit.COURSE
                  ? null
                  : Path.of(located.root().getPath()).resolve(located.folder());
            } else {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static void log(String message, Throwable e) {
      try {
         ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger().log(Level.INFO, message, e);
      } catch (RuntimeException | LinkageError var3) {
      }
   }
}
