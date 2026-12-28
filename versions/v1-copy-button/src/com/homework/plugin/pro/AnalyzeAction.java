package com.homework.plugin.pro;

import com.homework.plugin.northpanel.TaskButtons;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.lang.StyleCheckService;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import org.jetbrains.annotations.NotNull;

public class AnalyzeAction extends PluginAction {
   public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
      ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(StyleCheckService.class)
         .processStyleCheck(((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getCurrentTask());
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation()
         .setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.style.check"));
      e.getPresentation()
         .setEnabledAndVisible(
            TaskButtons.byTask(
                  TaskButtons.keyOf(((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).peekCurrentTask()), false
               )
               .styleCheck()
         );
   }
}
