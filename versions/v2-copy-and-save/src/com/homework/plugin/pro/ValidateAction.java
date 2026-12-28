package com.homework.plugin.pro;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.TaskValidationService;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import org.jetbrains.annotations.NotNull;

public class ValidateAction extends PluginAction {
   public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
      ((TaskValidationService)ApplicationManager.getApplication().getService(TaskValidationService.class))
         .validateTask(((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getCurrentTask());
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation().setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.validate"));
   }
}
