package com.homework.plugin.pro;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.TaskDispatcher;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import org.jetbrains.annotations.NotNull;

public class ChangeTaskAction extends PluginAction {
   public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
      ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).processChangeTask();
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation().setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.change"));
   }
}
