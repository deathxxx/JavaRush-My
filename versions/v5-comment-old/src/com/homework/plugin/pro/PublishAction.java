package com.homework.plugin.pro;

import com.homework.plugin.northpanel.PublishButton;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PublishService;
import com.homework.plugin.service.TaskDispatcher;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import org.jetbrains.annotations.NotNull;

public class PublishAction extends PluginAction {
   public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
      ((PublishService)ApplicationManager.getApplication().getService(PublishService.class))
         .publishTask(((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getCurrentTask());
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation().setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.publish"));
      e.getPresentation()
         .setEnabledAndVisible(PublishButton.shownFor(((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).peekCurrentTask()));
   }
}
