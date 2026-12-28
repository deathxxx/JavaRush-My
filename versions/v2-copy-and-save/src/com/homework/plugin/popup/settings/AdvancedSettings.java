package com.homework.plugin.popup.settings;

import com.homework.plugin.component.DialogButton;
import com.homework.plugin.component.SettingsDropdown;
import com.homework.plugin.component.ToggleTrueFalseButton;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.popup.PopupContent;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.UserSettingsService;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.user.settings.FontSizeVariant;
import com.homework.plugin.user.settings.LanguageSettingsVariant;
import com.homework.plugin.user.settings.UserSettings;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import java.util.logging.Level;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;

public class AdvancedSettings extends PopupContent {
   private static final UserSettingsService userSettingsService = (UserSettingsService)ApplicationManager.getApplication()
      .getService(UserSettingsService.class);
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final Color bgColor = PluginColorUtil.POPUP_BG;
   private final Color separatorColor = PluginColorUtil.POPUP_SEPARATOR;
   private Consumer<MouseEvent> applySettings;

   public AdvancedSettings() {
      BoxLayout boxLayout = new BoxLayout(this, 1);
      this.setLayout(boxLayout);
      this.setBackground(this.bgColor);
      this.add(this.createHeader());
      this.add(this.createBody());
      this.add(this.createFooter());
   }

   private JPanel createHeader() {
      JPanel header = new JPanel();
      header.setBackground(this.bgColor);
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      JLabel contentLabel = new JLabel(localizer.getString("settings.settings"));
      contentLabel.setFont(Fonts.label().deriveFont(1, 13.0F));
      contentLabel.setForeground(PluginColorUtil.POPUP_FONT_2);
      header.add(contentLabel);
      header.setBorder(Borders.empty(30, 0, 16, 0));
      header.setAlignmentX(0.0F);
      return header;
   }

   private JPanel createBody() {
      JPanel body = new JPanel();
      BoxLayout boxLayout = new BoxLayout(body, 1);
      body.setLayout(boxLayout);
      body.setBackground(this.bgColor);
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      UserSettings userSettings = userSettingsService.getUserSettings();
      ToggleTrueFalseButton isLightThemeButton = new ToggleTrueFalseButton(userSettings.isLightTheme(), true);
      body.add(this.createSettingsSection(localizer.getString("settings.light"), isLightThemeButton));
      body.add(this.getSeparator());
      ToggleTrueFalseButton isNoviceModeButton = new ToggleTrueFalseButton(userSettings.isNoviceMode(), true);
      body.add(this.createSettingsSection(localizer.getString("settings.novice"), isNoviceModeButton));
      body.add(this.getSeparator());
      ToggleTrueFalseButton isCloseFileButton = new ToggleTrueFalseButton(userSettings.isCloseFilesOnTaskChange(), true);
      body.add(this.createSettingsSection(localizer.getString("settings.close"), isCloseFileButton));
      body.add(this.getSeparator());
      ToggleTrueFalseButton isTaskPreviewButton = new ToggleTrueFalseButton(userSettings.isShowTaskPreview(), true);
      body.add(this.createSettingsSection(localizer.getString("settings.preview"), isTaskPreviewButton));
      body.add(this.getSeparator());
      SettingsDropdown fontSizeSettingsDropdown = new SettingsDropdown(FontSizeVariant.values(), true, userSettings.getConditionFontSize());
      body.add(this.createSettingsSection(localizer.getString("settings.font.size"), fontSizeSettingsDropdown));
      body.add(this.getSeparator());
      SettingsDropdown languageSettingsDropdown = new SettingsDropdown(LanguageSettingsVariant.getAvailableValues(), true, userSettings.getInterfaceLanguage());
      body.add(this.createSettingsSection(localizer.getString("settings.language"), languageSettingsDropdown));
      this.applySettings = e -> {
         UserSettings newUserSettings = new UserSettings();
         newUserSettings.setLightTheme(isLightThemeButton.getValue());
         newUserSettings.setNoviceMode(isNoviceModeButton.getValue());
         newUserSettings.setCloseFilesOnTaskChange(isCloseFileButton.getValue());
         newUserSettings.setShowTaskCards(userSettings.isShowTaskCards());
         newUserSettings.setConditionFont(userSettings.getConditionFont());
         newUserSettings.setConditionFontSize((FontSizeVariant)fontSizeSettingsDropdown.getSelectedItem());
         newUserSettings.setJdkVersion(userSettings.getJdkVersion());
         newUserSettings.setInterfaceLanguage((LanguageSettingsVariant)languageSettingsDropdown.getSelectedItem());
         newUserSettings.setNorthPanelShown(userSettings.isNorthPanelShown());
         newUserSettings.setShowTaskPreview(isTaskPreviewButton.getValue());
         userSettingsService.applyUserSettings(userSettings, newUserSettings);
      };
      body.setAlignmentX(0.0F);
      return body;
   }

   private JPanel createSettingsSection(String title, Component controlComponent) {
      JPanel settingsSection = new JPanel();
      settingsSection.setLayout(new BorderLayout(0, 0));
      settingsSection.setBorder(Borders.empty(16, 24));
      settingsSection.setBackground(this.bgColor);
      JLabel titleLabel = new JLabel(title);
      titleLabel.setFont(Fonts.label().deriveFont(13.0F));
      titleLabel.setForeground(PluginColorUtil.POPUP_FONT);
      settingsSection.add(titleLabel, "West");
      settingsSection.add(controlComponent, "East");
      settingsSection.setAlignmentX(0.0F);
      return settingsSection;
   }

   private JPanel createFooter() {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      JPanel footer = new JPanel(new FlowLayout(0, 16, 16));
      footer.setBorder(Borders.empty(0, 8, 8, 8));
      footer.setBackground(this.bgColor);
      DialogButton cancelButton = new DialogButton(localizer.getString("button.cancel"), false, 220, 44, 20);
      cancelButton.onClick(this.pluginRegistry::cancelActivePopup);
      DialogButton saveButton = new DialogButton(localizer.getString("button.save"), true, 220, 44, 20);
      saveButton.onClick(() -> {
         try {
            this.pluginRegistry.closeActivePopup(null);
            this.applySettings.accept(null);
         } catch (Exception ex) {
            LoggerService service = (LoggerService)ApplicationManager.getApplication().getService(LoggerService.class);
            service.getLogger().log(Level.SEVERE, "Exception while saving settings", ex);
         }
      });
      footer.add(cancelButton);
      footer.add(saveButton);
      footer.setAlignmentX(0.0F);
      return footer;
   }

   private JSeparator getSeparator() {
      JSeparator jSeparator = new JSeparator();
      jSeparator.setForeground(this.separatorColor);
      return jSeparator;
   }
}
