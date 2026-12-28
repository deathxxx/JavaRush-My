package com.homework.plugin.panel;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPlatform;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.lang.PluginPlatformService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.ui.components.JBTabbedPane;
import com.intellij.util.ui.JBUI.Borders;
import java.awt.BorderLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

public class PanelContainer extends JPanel {
   private final JBTabbedPane tabs;

   public PanelContainer(JComponent conditionPanel, JComponent styleCheckPanel) {
      super(new BorderLayout());
      this.setBorder(Borders.empty());
      conditionPanel.setBorder(Borders.empty());
      styleCheckPanel.setBorder(Borders.empty());
      boolean withStyleCheck = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
            .getService(PluginPlatformService.class)
            .getPluginPlatform()
         == PluginPlatform.INTELLIJ;
      if (!withStyleCheck) {
         this.tabs = null;
         this.add(conditionPanel, "Center");
      } else {
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         this.tabs = new JBTabbedPane();
         this.tabs.setBorder(Borders.empty());
         this.tabs.insertTab(localizer.getString("condition"), null, conditionPanel, localizer.getString("condition.show"), 0);
         this.tabs.insertTab(localizer.getString("style.check"), null, styleCheckPanel, localizer.getString("style.check.show"), 1);
         this.add(this.tabs, "Center");
      }
   }

   public void showCondition() {
      if (this.tabs != null) {
         this.tabs.setSelectedIndex(0);
      }
   }

   public void showStyleCheck() {
      if (this.tabs != null) {
         this.tabs.setSelectedIndex(1);
      }
   }
}
