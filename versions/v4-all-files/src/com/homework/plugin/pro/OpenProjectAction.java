package com.homework.plugin.pro;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginProjectService;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import org.jetbrains.annotations.NotNull;

public class OpenProjectAction extends PluginAction {
   public OpenProjectAction() {
      this.outliveClosedProjects();
   }

   public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
      ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).prepareAndInitProject();
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation()
         .setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.open.project"));
   }
}
