package com.homework.plugin.northpanel;

import com.homework.plugin.service.AuthenticationService;
import com.homework.plugin.service.NorthPanelHolder;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.UserSettingsService;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.WeakListeners;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.IdeRootPaneNorthExtension;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.JComponent;
import javax.swing.JPanel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MainNorthPanelExtension implements IdeRootPaneNorthExtension {
   private final WeakListeners<JPanel> containers = new WeakListeners<>();

   @Nullable
   public JComponent createComponent(@NotNull Project project, boolean b) {
      ((NorthPanelHolder)ApplicationManager.getApplication().getService(NorthPanelHolder.class)).setNorthPanel(this);
      JPanel container = new JPanel(new BorderLayout(0, 0));
      container.setPreferredSize(new Dimension(0, 64));
      container.setBackground(PluginColorUtil.NORTH_PANEL_BG_1);
      this.containers.add(container);
      container.setVisible(
         ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().isNorthPanelShown()
      );
      ApplicationManager.getApplication().executeOnPooledThread(() -> {
         PluginImageUtil.preloadNorthPanelImages();
         PluginImageUtil.preloadTaskCardImages();
         ApplicationManager.getApplication().invokeLater(() -> {
            container.add(this.buildContent(), "Center");
            container.revalidate();
            container.repaint();
            ((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).userInfoRefreshed();
         }, PluginUnload.EXPIRED);
      });
      return container;
   }

   private JComponent buildContent() {
      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      NorthPanelVisualisationMode currentVisualisationMode = repaintService.getCurrentVisualisationMode();
      JPanel jPanel = new JPanel(new BorderLayout(0, 0));
      NorthPanelPart westPanel = new WestPanel(currentVisualisationMode);
      NorthPanelPart centralPanel = new CentralPanel(currentVisualisationMode);
      NorthPanelPart eastPanel = new EastPanel(currentVisualisationMode);
      repaintService.registerNorthPanelPart(westPanel);
      repaintService.registerNorthPanelPart(centralPanel);
      repaintService.registerNorthPanelPart(eastPanel);
      jPanel.add(westPanel, "West");
      jPanel.add(centralPanel, "Center");
      jPanel.add(eastPanel, "East");
      jPanel.setPreferredSize(new Dimension((int)jPanel.getPreferredSize().getWidth(), 64));
      jPanel.setBackground(PluginColorUtil.NORTH_PANEL_BG_1);
      return jPanel;
   }

   public void rebuild() {
      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      PluginRegistry registry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
      int[] rebuilt = new int[]{0};
      this.containers.forEach(container -> {
         if (NorthPanelRebuild.shouldRebuild(container.getComponentCount(), container.isDisplayable())) {
            for (Component content : container.getComponents()) {
               if (content instanceof JPanel inner) {
                  registry.forgetComponentsUnder(inner);

                  for (Component part : inner.getComponents()) {
                     if (part instanceof NorthPanelPart northPanelPart) {
                        repaintService.forgetNorthPanelPart(northPanelPart);
                     }
                  }
               }
            }

            container.removeAll();
            container.add(this.buildContent(), "Center");
            container.revalidate();
            container.repaint();
            rebuilt[0]++;
         }
      });
      if (rebuilt[0] > 0) {
         ((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).userInfoRefreshed();
      }
   }

   public void hide() {
      this.setVisibleEverywhere(false);
   }

   public void show() {
      this.setVisibleEverywhere(true);
   }

   private void setVisibleEverywhere(boolean visible) {
      this.containers.forEach(container -> container.setVisible(visible));
   }

   public int liveContainerCount() {
      return this.containers.size();
   }

   @NotNull
   public String getKey() {
      return "S";
   }
}
