package com.homework.plugin.service;

import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.homework.plugin.task.Task;
import com.intellij.execution.Location;
import com.intellij.execution.ProgramRunnerUtil;
import com.intellij.execution.PsiLocation;
import com.intellij.execution.RunManager;
import com.intellij.execution.RunnerAndConfigurationSettings;
import com.intellij.execution.actions.ConfigurationContext;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.psi.PsiElement;

public final class GoTaskRunDebugService implements TaskRunDebugService {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);

   @Override
   public void runTask(Task task) {
      ApplicationManager.getApplication().runWriteAction(() -> {
         PsiElement psiFile = this.taskFilesService.getEntryPoint(task);
         Location<PsiElement> psiElementLocation = PsiLocation.fromPsiElement(psiFile);
         ConfigurationContext context = new ConfigurationContext(psiElementLocation.getPsiElement());
         RunnerAndConfigurationSettings conf = context.getConfiguration();
         RunManager runManager = RunManager.getInstance(this.pluginRegistry.getCurrentProject());
         runManager.addConfiguration(conf);
         runManager.setSelectedConfiguration(conf);
         runManager.getAllConfigurationsList();
         ProgramRunnerUtil.executeConfiguration(conf, DefaultRunExecutor.getRunExecutorInstance());
      });
   }

   @Override
   public void debugTask(Task task) {
      ApplicationManager.getApplication().runWriteAction(() -> {
         PsiElement psiFile = this.taskFilesService.getEntryPoint(task);
         Location<PsiElement> psiElementLocation = PsiLocation.fromPsiElement(psiFile);
         ConfigurationContext context = new ConfigurationContext(psiElementLocation.getPsiElement());
         RunnerAndConfigurationSettings conf = context.getConfiguration();
         RunManager runManager = RunManager.getInstance(this.pluginRegistry.getCurrentProject());
         runManager.addConfiguration(conf);
         runManager.setSelectedConfiguration(conf);
         runManager.getAllConfigurationsList();
         ProgramRunnerUtil.executeConfiguration(conf, DefaultDebugExecutor.getDebugExecutorInstance());
      });
   }
}
