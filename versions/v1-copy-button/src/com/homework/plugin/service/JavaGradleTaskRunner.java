package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.GradleTaskRunner;
import com.homework.plugin.task.GradleUtf8Output;
import com.homework.plugin.task.JavaRunSetup;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PlatformCollections;
import com.intellij.execution.Executor;
import com.intellij.execution.ProgramRunnerUtil;
import com.intellij.execution.RunManager;
import com.intellij.execution.RunnerAndConfigurationSettings;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.externalSystem.model.ProjectSystemId;
import com.intellij.openapi.externalSystem.model.execution.ExternalSystemTaskExecutionSettings;
import com.intellij.openapi.externalSystem.service.execution.AbstractExternalSystemTaskConfigurationType;
import com.intellij.openapi.externalSystem.service.execution.ExternalSystemRunConfiguration;
import com.intellij.openapi.externalSystem.service.execution.ProgressExecutionMode;
import com.intellij.openapi.externalSystem.task.TaskCallback;
import com.intellij.openapi.externalSystem.util.ExternalSystemApiUtil;
import com.intellij.openapi.externalSystem.util.ExternalSystemUtil;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.io.FileUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class JavaGradleTaskRunner implements GradleTaskRunner {
   private static final ProjectSystemId GRADLE = new ProjectSystemId("GRADLE");
   private final Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   @Override
   public boolean build(Project project, final String folderPath, String title, final Consumer<Boolean> outcome) {
      if (usable(project) && folderPath != null) {
         ExternalSystemTaskExecutionSettings settings = settings(folderPath, "build", JavaRunSetup.configurationName(title, "build"), null);
         ExternalSystemUtil.runTask(settings, "Run", project, GRADLE, new TaskCallback() {
            public void onSuccess() {
               JavaGradleTaskRunner.this.report(outcome, true, folderPath);
            }

            public void onFailure() {
               JavaGradleTaskRunner.this.report(outcome, false, folderPath);
            }
         }, ProgressExecutionMode.IN_BACKGROUND_ASYNC, true);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean runConfiguration(Project project, String folderPath, String gradleTask, String configurationName, boolean debug) {
      if (usable(project) && folderPath != null && gradleTask != null) {
         AbstractExternalSystemTaskConfigurationType type = ExternalSystemUtil.findConfigurationType(GRADLE);
         if (type == null) {
            this.log.log(Level.INFO, "Gradle: no run configuration type, " + gradleTask + " of " + folderPath + " is not run");
            return false;
         }

         RunManager runManager = RunManager.getInstance(project);
         List<JavaRunSetup.Configuration> existing = new ArrayList<>();
         Set<String> names = new TreeSet<>();

         for (RunnerAndConfigurationSettings candidate : runManager.getConfigurationSettingsList(type)) {
            names.add(candidate.getName());
            if (candidate.getConfiguration() instanceof ExternalSystemRunConfiguration configuration) {
               ExternalSystemTaskExecutionSettings its = configuration.getSettings();
               existing.add(
                  new JavaRunSetup.Configuration(
                     candidate.getName(),
                     FileUtil.pathsEqual(its.getExternalProjectPath(), folderPath),
                     new ArrayList<>(its.getTaskNames()),
                     candidate.isTemporary()
                  )
               );
            }
         }

         Executor executor = debug ? DefaultDebugExecutor.getDebugExecutorInstance() : DefaultRunExecutor.getRunExecutorInstance();
         String initScript = GradleUtf8InitScript.ensure(this.log);
         String reused = JavaRunSetup.reuse(existing, configurationName, gradleTask);
         RunnerAndConfigurationSettings run = reused == null ? null : runManager.findConfigurationByTypeAndName(type, reused);
         if (run != null && run.getConfiguration() instanceof ExternalSystemRunConfiguration configuration) {
            ExternalSystemTaskExecutionSettings its = configuration.getSettings();
            String before = its.getScriptParameters();
            String after = GradleUtf8Output.scriptParameters(before, initScript);
            if (!Objects.equals(before, after)) {
               its.setScriptParameters(after);
               this.log.log(Level.INFO, "Gradle: script parameters of \"" + run.getName() + "\" updated for UTF-8 output");
            }
         }

         if (run == null) {
            String name = JavaRunSetup.freeName(names, configurationName);
            ExternalSystemTaskExecutionSettings settings = settings(folderPath, gradleTask, name, initScript);
            run = ExternalSystemUtil.createExternalSystemRunnerAndConfigurationSettings(settings, project, GRADLE);
            if (run == null) {
               this.log.log(Level.INFO, "Gradle: no run configuration for " + gradleTask + " of " + folderPath + ", running the task");
               ExternalSystemUtil.runTask(settings, executor.getId(), project, GRADLE, null, ProgressExecutionMode.IN_BACKGROUND_ASYNC, true);
               return true;
            }

            run.setName(name);
            runManager.addConfiguration(run);
            this.log.log(Level.INFO, "Gradle: run configuration \"" + name + "\" created for " + folderPath);
         }

         ProgramRunnerUtil.executeConfiguration(run, executor);
         return true;
      } else {
         return false;
      }
   }

   private void report(Consumer<Boolean> outcome, boolean success, String folderPath) {
      try {
         outcome.accept(success);
      } catch (Exception e) {
         Failures.logUnlessCancelled(this.log, "Gradle: the outcome of build in " + folderPath + " was not shown", e);
      }
   }

   private static ExternalSystemTaskExecutionSettings settings(String folderPath, String gradleTask, String name, String initScript) {
      ExternalSystemTaskExecutionSettings settings = new ExternalSystemTaskExecutionSettings();
      settings.setExternalProjectPath(folderPath);
      settings.setTaskNames(PlatformCollections.listOf(gradleTask));
      settings.setExternalSystemIdString(GRADLE.getId());
      settings.setExecutionName(name);
      if (initScript != null) {
         settings.setScriptParameters(GradleUtf8Output.scriptParameters(null, initScript));
      }

      return settings;
   }

   private static boolean usable(Project project) {
      return project != null && !project.isDisposed() && ExternalSystemApiUtil.getManager(GRADLE) != null;
   }
}
