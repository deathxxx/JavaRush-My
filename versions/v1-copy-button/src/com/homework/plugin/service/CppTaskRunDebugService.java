package com.homework.plugin.service;

import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.homework.plugin.task.Task;
import com.homework.plugin.util.WriteIntent;
import com.intellij.execution.Executor;
import com.intellij.execution.ProgramRunnerUtil;
import com.intellij.execution.PsiLocation;
import com.intellij.execution.RunManager;
import com.intellij.execution.RunnerAndConfigurationSettings;
import com.intellij.execution.actions.ConfigurationContext;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.psi.PsiElement;

public final class CppTaskRunDebugService implements TaskRunDebugService {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);

   @Override
   public void runTask(Task task) {
      this.start(task, DefaultRunExecutor.getRunExecutorInstance());
   }

   @Override
   public void debugTask(Task task) {
      this.start(task, DefaultDebugExecutor.getDebugExecutorInstance());
   }

   private void start(Task task, Executor executor) {
      WriteIntent.run(() -> this.startUnderIntent(task, executor));
   }

   private void startUnderIntent(Task task, Executor executor) {
      PsiElement psiFile = this.taskFilesService.getEntryPoint(task);
      if (psiFile == null) {
         NoRunConfiguration.entryMissing(this.pluginRegistry.getCurrentProject(), task);
      } else {
         RunnerAndConfigurationSettings conf = new ConfigurationContext(PsiLocation.fromPsiElement(psiFile).getPsiElement()).getConfiguration();
         if (conf == null) {
            NoRunConfiguration.tell(this.pluginRegistry.getCurrentProject(), task);
         } else {
            RunManager runManager = RunManager.getInstance(this.pluginRegistry.getCurrentProject());
            runManager.addConfiguration(conf);
            runManager.setSelectedConfiguration(conf);
            ProgramRunnerUtil.executeConfiguration(conf, executor);
         }
      }
   }
}
