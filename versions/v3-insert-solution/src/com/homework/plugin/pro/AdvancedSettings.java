package com.homework.plugin.pro;

import com.homework.plugin.popup.PluginPopupFactory;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginRegistry;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.ui.popup.JBPopup;
import org.jetbrains.annotations.NotNull;

public class AdvancedSettings extends PluginAction {
   public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
      JBPopup advancedSettingsPopup = PluginPopupFactory.getInstance().createAdvancedSettingsPopup();
      ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).setActivePopup(advancedSettingsPopup);
      advancedSettingsPopup.showInFocusCenter();
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation()
         .setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("settings.settings"));
   }
}
