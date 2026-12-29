package com.homework.plugin.service;

import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.log.PluginLog;
import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.homework.plugin.task.Task;
import com.intellij.execution.Executor;
import com.intellij.execution.ProgramRunnerUtil;
import com.intellij.execution.RunManager;
import com.intellij.execution.RunnerAndConfigurationSettings;
import com.intellij.execution.configurations.RunConfiguration;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.execution.runners.ExecutionEnvironmentBuilder;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;

public final class CSharpTaskRunDebugService implements TaskRunDebugService {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);

   @Override
   public void runTask(Task task) {
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      if (settings.getProfessionOrUnknown() == ProfessionInfo.FRONTEND_FULLSTACK) {
         BrowserUtil.browse(this.taskFilesService.getEntryPointFile(task));
         MentorRunWatch.openedInBrowser(this.pluginRegistry.getCurrentProject());
      } else {
         RunnerAndConfigurationSettings selected = RunManager.getInstance(this.pluginRegistry.getCurrentProject()).getSelectedConfiguration();
         if (selected == null) {
            NoRunConfiguration.tell(this.pluginRegistry.getCurrentProject(), task);
         } else {
            ApplicationManager.getApplication().runWriteAction(() -> {
               RunnerAndConfigurationSettings runConfig = selected;
               RunConfiguration configuration = runConfig.getConfiguration();
               Executor runExecutorInstance = DefaultRunExecutor.getRunExecutorInstance();

               try {
                  ExecutionEnvironmentBuilder executionEnvironmentBuilder = ExecutionEnvironmentBuilder.create(runExecutorInstance, configuration);
                  ProgramRunnerUtil.executeConfiguration(executionEnvironmentBuilder.build(), false, true);
               } catch (Exception e) {
                  PluginLog.severe("Cannot run the C# task", e);
               }
            });
         }
      }
   }

   @Override
   public void debugTask(Task task) {
      RunnerAndConfigurationSettings selected = RunManager.getInstance(this.pluginRegistry.getCurrentProject()).getSelectedConfiguration();
      if (selected == null) {
         NoRunConfiguration.tell(this.pluginRegistry.getCurrentProject(), task);
      } else {
         ApplicationManager.getApplication().runWriteAction(() -> {
            RunnerAndConfigurationSettings runConfig = selected;
            RunConfiguration configuration = runConfig.getConfiguration();
            Executor debugExecutorInstance = DefaultDebugExecutor.getDebugExecutorInstance();

            try {
               ExecutionEnvironmentBuilder executionEnvironmentBuilder = ExecutionEnvironmentBuilder.create(debugExecutorInstance, configuration);
               ProgramRunnerUtil.executeConfiguration(executionEnvironmentBuilder.build(), false, true);
            } catch (Exception e) {
               PluginLog.severe("Cannot debug the C# task", e);
            }
         });
      }
   }
}
