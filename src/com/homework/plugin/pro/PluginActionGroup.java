package com.homework.plugin.pro;

import com.homework.plugin.service.AuthenticationService;
import com.homework.plugin.service.UserSettingsService;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import com.intellij.openapi.application.ApplicationManager;
import org.jetbrains.annotations.NotNull;

public class PluginActionGroup extends DefaultActionGroup {
   @NotNull
   public ActionUpdateThread getActionUpdateThread() {
      return ActionUpdateThread.BGT;
   }

   public void update(@NotNull AnActionEvent e) {
      boolean noviceMode = ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().isNoviceMode();
      boolean authenticated = ((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).isAuthenticated();
      e.getPresentation().setEnabledAndVisible(!noviceMode && authenticated);
   }
}
