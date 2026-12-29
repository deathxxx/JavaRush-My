package com.homework.plugin.pro;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.UserSettingsService;
import com.homework.plugin.user.settings.UserSettings;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.ToggleAction;
import com.intellij.openapi.application.ApplicationManager;
import org.jetbrains.annotations.NotNull;

public class ShowNorthPanel extends ToggleAction {
   @NotNull
   public ActionUpdateThread getActionUpdateThread() {
      return ActionUpdateThread.EDT;
   }

   public boolean isSelected(@NotNull AnActionEvent anActionEvent) {
      return ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().isNorthPanelShown();
   }

   public void setSelected(@NotNull AnActionEvent anActionEvent, boolean b) {
      UserSettings userSettings = ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings();
      userSettings.setNorthPanelShown(b);
      ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).applyUserSettings(userSettings);
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation()
         .setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.north.panel"));
      super.update(e);
   }
}
