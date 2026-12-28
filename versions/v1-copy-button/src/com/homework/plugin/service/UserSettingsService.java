package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.MainNorthPanelExtension;
import com.homework.plugin.panel.ConditionPanel;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.user.settings.LanguageSettingsVariant;
import com.homework.plugin.user.settings.SettingsEdit;
import com.homework.plugin.user.settings.UserSettings;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ApplicationNamesInfo;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.ui.Messages;
import java.util.Objects;
import java.util.logging.Logger;

public final class UserSettingsService {
   private final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final IdeaInterfaceService ideaInterfaceService = (IdeaInterfaceService)ApplicationManager.getApplication().getService(IdeaInterfaceService.class);
   private UserSettings currentUserSettings = this.settings.getUserSettings();
   private UserSettings previousUserSettings = this.currentUserSettings;

   public UserSettings getUserSettings() {
      return this.copy(this.currentUserSettings);
   }

   public void applyUserSettings(UserSettings userSettings) {
      this.applyUserSettings(this.currentUserSettings, userSettings);
   }

   public void applyUserSettings(UserSettings snapshot, UserSettings edited) {
      synchronized (this) {
         this.previousUserSettings = this.currentUserSettings;
         this.currentUserSettings = SettingsEdit.resolve(snapshot, edited, this.currentUserSettings);
      }

      this.handleLightThemeProperty(this.currentUserSettings);
      this.handleNoviceModeProperty(this.currentUserSettings);
      this.handleNorthPanelProperty(this.currentUserSettings);
      this.handleFontSizeProperty(this.currentUserSettings);
      this.handleLanguageProperty(this.currentUserSettings);
      this.settings.setUserSettings(this.currentUserSettings);
   }

   public void setDefaultLanguage(LanguageSettingsVariant language) {
      LanguageSettingsVariant before;
      synchronized (this) {
         UserSettings target = this.currentUserSettings;
         if (target.isLanguageChosen()) {
            return;
         }

         before = target.getInterfaceLanguage();
         target.setInterfaceLanguage(language);
         this.settings.setUserSettings(target);
      }

      if (before != language) {
         ApplicationManager.getApplication().invokeLater(() -> {
            MainNorthPanelExtension northPanel = ((NorthPanelHolder)ApplicationManager.getApplication().getService(NorthPanelHolder.class)).getNorthPanel();
            if (northPanel != null) {
               northPanel.rebuild();
            }
         }, ModalityState.any(), PluginUnload.EXPIRED);
      }
   }

   public void adoptIdeTheme(boolean dark) {
      synchronized (this) {
         if (this.currentUserSettings.isLightTheme() == !dark) {
            return;
         }

         this.currentUserSettings.setLightTheme(!dark);
         this.settings.setUserSettings(this.currentUserSettings);
      }

      ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).repaintToggleDayNightContainer();
   }

   private void handleLightThemeProperty(UserSettings userSettings) {
      if (this.previousUserSettings.isLightTheme() != userSettings.isLightTheme()) {
         this.ideaInterfaceService.switchColorScheme(userSettings.isLightTheme());
      }
   }

   private void handleNoviceModeProperty(UserSettings userSettings) {
      if (this.previousUserSettings.isNoviceMode() != userSettings.isNoviceMode()) {
         if (!userSettings.isNoviceMode()) {
            LocalizationService localizationService = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            String ideName = ApplicationNamesInfo.getInstance().getFullProductName();
            int answer = Messages.showYesNoDialog(
               String.format(localizationService.getString("pro.mode.warning"), ideName),
               localizationService.getString("pro.mode.warning.title"),
               localizationService.getString("button.yes"),
               localizationService.getString("button.no"),
               Messages.getWarningIcon()
            );
            if (answer != 0) {
               userSettings.setNoviceMode(true);
               return;
            }
         }

         NoviceService noviceService = (NoviceService)ApplicationManager.getApplication().getService(NoviceService.class);
         noviceService.switchMode(userSettings.isNoviceMode());
      }
   }

   private void handleNorthPanelProperty(UserSettings userSettings) {
      if (this.previousUserSettings.isNorthPanelShown() != userSettings.isNorthPanelShown()) {
         ((IdeaInterfaceService)ApplicationManager.getApplication().getService(IdeaInterfaceService.class))
            .setNorthPanelShown(userSettings.isNorthPanelShown());
      }
   }

   private void handleFontSizeProperty(UserSettings userSettings) {
      if (this.previousUserSettings.getConditionFontSize() != userSettings.getConditionFontSize()) {
         ConditionPanel conditionPanel = ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).getConditionPanel();
         if (Objects.nonNull(conditionPanel)) {
            conditionPanel.refresh();
         }
      }
   }

   private void handleLanguageProperty(UserSettings userSettings) {
      if (this.previousUserSettings.getInterfaceLanguage() != userSettings.getInterfaceLanguage()) {
         LocalizationService localizationService = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         ApplicationManager.getApplication()
            .invokeLater(
               () -> PluginNotifications.inform(
                  localizationService.getString("language.change.warning.title"), localizationService.getString("language.change.warning")
               ),
               PluginUnload.EXPIRED
            );
      }
   }

   private UserSettings copy(UserSettings userSettings) {
      UserSettings result = new UserSettings();
      result.setLightTheme(userSettings.isLightTheme());
      result.setNoviceMode(userSettings.isNoviceMode());
      result.setCloseFilesOnTaskChange(userSettings.isCloseFilesOnTaskChange());
      result.setShowTaskCards(userSettings.isShowTaskCards());
      result.setConditionAsPlainText(userSettings.isConditionAsPlainText());
      result.setConditionFont(userSettings.getConditionFont());
      result.setConditionFontSize(userSettings.getConditionFontSize());
      result.setJdkVersion(userSettings.getJdkVersion());
      result.setInterfaceLanguage(userSettings.getInterfaceLanguage());
      result.setLanguageChosen(userSettings.isLanguageChosen());
      result.setNorthPanelShown(userSettings.isNorthPanelShown());
      result.setShowTaskPreview(userSettings.isShowTaskPreview());
      return result;
   }
}
