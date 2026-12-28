package com.homework.plugin.service;

import com.homework.plugin.log.PluginLog;
import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.homework.plugin.task.PythonRunSetup;
import com.homework.plugin.task.RunRoute;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.PluginUnload;
import com.intellij.execution.ExecutionException;
import com.intellij.execution.Executor;
import com.intellij.execution.RunManager;
import com.intellij.execution.RunnerAndConfigurationSettings;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.execution.runners.ExecutionEnvironmentBuilder;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleUtilCore;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.jetbrains.python.run.AbstractPythonRunConfiguration;
import com.jetbrains.python.run.PythonConfigurationType;
import com.jetbrains.python.run.PythonRunConfiguration;

public final class PythonTaskRunDebugService implements TaskRunDebugService {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);

   @Override
   public void runTask(Task task) {
      if (!this.javaCourseInPyCharm(task)) {
         VirtualFile entryPointFile = this.taskFilesService.getEntryPointFile(task);
         if (entryPointFile != null && this.taskFilesService.isPythonFile(entryPointFile)) {
            if (!this.interpreterMissing(task)) {
               ApplicationManager.getApplication().runWriteAction(() -> {
                  RunnerAndConfigurationSettings runConfig = this.createRunSettings(task, entryPointFile);
                  ApplicationManager.getApplication().invokeLater(() -> {
                     try {
                        Executor runExecutor = DefaultRunExecutor.getRunExecutorInstance();
                        ExecutionEnvironmentBuilder environmentBuilder = ExecutionEnvironmentBuilder.create(runExecutor, runConfig);
                        environmentBuilder.buildAndExecute();
                     } catch (ExecutionException e) {
                        PluginLog.severe("Cannot run the Python task", e);
                     }
                  }, PluginUnload.EXPIRED);
               });
            }
         } else if (entryPointFile != null && "html".equalsIgnoreCase(entryPointFile.getExtension())) {
            BrowserUtil.browse(entryPointFile);
            MentorRunWatch.openedInBrowser(this.pluginRegistry.getCurrentProject());
         } else {
            this.entryPointMissing(task);
         }
      }
   }

   @Override
   public void debugTask(Task task) {
      if (!this.javaCourseInPyCharm(task)) {
         VirtualFile entryPointFile = this.taskFilesService.getEntryPointFile(task);
         if (entryPointFile != null && this.taskFilesService.isPythonFile(entryPointFile)) {
            if (!this.interpreterMissing(task)) {
               ApplicationManager.getApplication().runWriteAction(() -> {
                  RunnerAndConfigurationSettings runConfig = this.createRunSettings(task, entryPointFile);
                  ApplicationManager.getApplication().invokeLater(() -> {
                     try {
                        Executor runExecutor = DefaultDebugExecutor.getDebugExecutorInstance();
                        ExecutionEnvironmentBuilder environmentBuilder = ExecutionEnvironmentBuilder.create(runExecutor, runConfig);
                        environmentBuilder.buildAndExecute();
                     } catch (ExecutionException e) {
                        PluginLog.severe("Cannot debug the Python task", e);
                     }
                  }, PluginUnload.EXPIRED);
               });
            }
         } else if (entryPointFile != null && "html".equalsIgnoreCase(entryPointFile.getExtension())) {
            BrowserUtil.browse(entryPointFile);
            MentorRunWatch.openedInBrowser(this.pluginRegistry.getCurrentProject());
         } else {
            this.entryPointMissing(task);
         }
      }
   }

   private boolean javaCourseInPyCharm(Task task) {
      if (task != null && RunRoute.of(task.getNormalizedKey(), PluginPlatform.PYCHARM) == RunRoute.Exit.ELSEWHERE) {
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         PluginNotifications.warnOnce("run.environment", localizer.getString("run.idea.only.title"), localizer.getString("run.idea.only"));
         MentorRunWatch.refused(
            this.pluginRegistry.getCurrentProject(), "wrong_ide", localizer.getString("run.idea.only.title"), localizer.getString("run.idea.only")
         );
         return true;
      } else {
         return false;
      }
   }

   private boolean interpreterMissing(Task task) {
      Project project = this.pluginRegistry.getCurrentProject();
      boolean missing = (Boolean)ReadAction.compute(
         () -> PythonRunSetup.interpreterMissing(task.getNormalizedKey(), () -> AbstractPythonRunConfiguration.getValidModules(project))
      );
      if (missing) {
         Python2026ModuleSetup.ensureLater(project, task.getNormalizedKey());
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         PluginNotifications.warnOnce(
            "run.environment",
            localizer.getString("run.python.interpreter.title"),
            String.format(localizer.getString("run.python.interpreter.missing"), HtmlSafeText.escape(task.getTitle()))
         );
         MentorRunWatch.refused(
            project,
            "no_interpreter",
            localizer.getString("run.python.interpreter.title"),
            String.format(localizer.getString("run.python.interpreter.missing"), HtmlSafeText.escape(task.getTitle()))
         );
      }

      return missing;
   }

   private void entryPointMissing(Task task) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      String title = localizer.getString("window.error.title");
      String body = String.format(localizer.getString("task.entry.point.missing"), HtmlSafeText.escape(task.getTitle()));
      PluginNotifications.warn(title, body);
      MentorRunWatch.refused(this.pluginRegistry.getCurrentProject(), "no_entry", title, body);
   }

   private RunnerAndConfigurationSettings createRunSettings(Task task, VirtualFile entryPointFile) {
      Project project = this.pluginRegistry.getCurrentProject();
      RunnerAndConfigurationSettings runConfig = RunManager.getInstance(project)
         .createConfiguration(task.getTitle(), PythonConfigurationType.getInstance().getFactory());
      if (runConfig.getConfiguration() instanceof PythonRunConfiguration pythonRunConfiguration) {
         pythonRunConfiguration.setScriptName(entryPointFile.getPath());
         String normalizedKey = task.getNormalizedKey();
         if (PythonRunSetup.useEntryFolderAsWorkingDir(normalizedKey, task.getQuestTitle())) {
            pythonRunConfiguration.setWorkingDirectory(entryPointFile.getParent().getPath());
         }

         Module module = PythonRunSetup.runModule(
            normalizedKey, () -> ModuleUtilCore.findModuleForFile(entryPointFile, project), () -> AbstractPythonRunConfiguration.getValidModules(project)
         );
         if (module != null) {
            pythonRunConfiguration.setModule(module);
            pythonRunConfiguration.setUseModuleSdk(true);
         }
      }

      return runConfig;
   }
}
