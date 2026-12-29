package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.MainNorthPanelExtension;
import com.homework.plugin.util.WriteIntent;
import com.intellij.ide.actions.QuickChangeLookAndFeel;
import com.intellij.ide.ui.LafManager;
import com.intellij.ide.ui.UISettings;
import com.intellij.ide.ui.laf.UIThemeLookAndFeelInfo;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.options.SearchableConfigurable;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.ui.JBColor;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class IdeaInterfaceService {
   private static final String PLUGINS_PAGE_ID = "preferences.pluginManager";
   private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   static final String CHROME_RESTORED_KEY = "com.homework.plugin.ideChromeRestored";

   public void setUpPluginInterface(boolean ourCourseProject) {
      UserSettingsService userSettingsService = (UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class);
      boolean noviceMode = userSettingsService.getUserSettings().isNoviceMode();
      if (InterfaceScope.mayApplyTheme(ourCourseProject)) {
         this.switchColorScheme(userSettingsService.getUserSettings().isLightTheme());
      } else if (ourCourseProject) {
         userSettingsService.adoptIdeTheme(!JBColor.isBright());
      }

      if (InterfaceScope.mayHideIdeChrome(ourCourseProject, noviceMode)) {
         this.hideIdeaNavBars();
      } else {
         this.restoreIdeChromeOnce(ourCourseProject);
      }

      if (noviceMode) {
         this.setNorthPanelShown(true);
      } else {
         this.setNorthPanelShown(userSettingsService.getUserSettings().isNorthPanelShown());
      }

      LOG.log(Level.INFO, "Plugin interface set (our project: " + ourCourseProject + ", novice: " + noviceMode + ")");
   }

   void restoreIdeChromeOnce(boolean ourCourseProject) {
      PropertiesComponent memory = PropertiesComponent.getInstance();
      if (InterfaceScope.restoresIdeChrome(ourCourseProject, memory.getBoolean("com.homework.plugin.ideChromeRestored", false))) {
         UISettings ui = UISettings.getInstance();
         InterfaceScope.ChromeToRestore what = InterfaceScope.chromeToRestore(ui.getShowMainMenu(), ui.getShowNavigationBar());
         memory.setValue("com.homework.plugin.ideChromeRestored", true);
         if (what != InterfaceScope.ChromeToRestore.NOTHING) {
            ui.setShowMainMenu(true);
            if (what == InterfaceScope.ChromeToRestore.MENU_AND_NAVBAR) {
               ui.setShowNavigationBar(true);
            }

            WriteIntent.run(ui::fireUISettingsChanged);
            LOG.log(
               Level.INFO,
               "IDE " + (what == InterfaceScope.ChromeToRestore.MENU ? "menu" : "menu and navigation bar") + " shown once: an earlier build used to hide them"
            );
         }
      }
   }

   public void disablePluginInterface() {
      UISettings settingInstance = UISettings.getInstance();
      settingInstance.setShowMainMenu(true);
      settingInstance.setShowMainToolbar(true);
      settingInstance.setShowNavigationBar(true);
      LOG.log(Level.INFO, "Plugin interface disabled.");
   }

   public void openPluginsPage() {
      Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
      if (project == null || project.isDisposed()) {
         Project[] open = ProjectManager.getInstance().getOpenProjects();
         project = open.length > 0 ? open[0] : null;
      }

      ShowSettingsUtil.getInstance()
         .showSettingsDialog(
            project,
            configurable -> configurable instanceof SearchableConfigurable
               && "preferences.pluginManager".equals(((SearchableConfigurable)configurable).getId()),
            null
         );
   }

   public void disablePlugin() {
      LOG.log(Level.INFO, "Opening the plugins page so the student can disable the plugin");
      this.openPluginsPage();
   }

   public void switchColorScheme(boolean lightTheme) {
      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      LafManager lafManager = LafManager.getInstance();

      try {
         UIThemeLookAndFeelInfo target = lightTheme ? lafManager.getDefaultLightLaf() : lafManager.getDefaultDarkLaf();
         if (target == null) {
            LOG.log(Level.WARNING, "The IDE has no default " + (lightTheme ? "light" : "dark") + " theme; not switching");
            return;
         }

         WriteIntent.run(() -> {
            if (lafManager.getAutodetect()) {
               LOG.log(Level.INFO, "Theme follows the OS in the IDE settings; the student chose explicitly, switching that off");
               lafManager.setAutodetect(false);
            }

            QuickChangeLookAndFeel.switchLafAndUpdateUI(lafManager, target, false);
         });
         repaintService.repaintToggleDayNightContainer();
      } catch (Exception e) {
         LOG.log(Level.SEVERE, "Error during LaF switch.", e);
      }
   }

   public void hideIdeaNavBars() {
      UISettings settingInstance = UISettings.getInstance();
      settingInstance.setShowMainMenu(false);
      settingInstance.setShowMainToolbar(false);
      settingInstance.setShowNavigationBar(false);
      WriteIntent.run(settingInstance::fireUISettingsChanged);
   }

   public void showIdeaNavBars() {
      UISettings settingInstance = UISettings.getInstance();
      settingInstance.setShowMainMenu(true);
      settingInstance.setShowMainToolbar(true);
      settingInstance.setShowNavigationBar(true);
      WriteIntent.run(settingInstance::fireUISettingsChanged);
   }

   public void setNorthPanelShown(boolean northPanelShown) {
      for (MainNorthPanelExtension northPanel : ((NorthPanelHolder)ApplicationManager.getApplication().getService(NorthPanelHolder.class)).getAllNorthPanels()) {
         if (northPanelShown) {
            northPanel.show();
         } else {
            northPanel.hide();
         }
      }
   }
}
