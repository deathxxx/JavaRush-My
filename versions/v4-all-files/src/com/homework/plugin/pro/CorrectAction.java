package com.homework.plugin.pro;

import com.homework.plugin.service.CorrectSolutionService;
import com.homework.plugin.service.LocalizationService;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import org.jetbrains.annotations.NotNull;

public class CorrectAction extends PluginAction {
   public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
      ((CorrectSolutionService)ApplicationManager.getApplication().getService(CorrectSolutionService.class)).showCorrectSolution();
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation().setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.correct"));
   }
}
