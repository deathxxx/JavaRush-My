package com.homework.plugin.northpanel;

import com.homework.plugin.component.ToggleDayNightButton;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.popup.PluginPopupFactory;
import com.homework.plugin.service.AuthenticationService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.UserSettingsService;
import com.homework.plugin.service.synchronizer.SynchronizeManager;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.util.DisplayName;
import com.homework.plugin.util.PopupShow;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.ui.awt.RelativePoint;
import com.intellij.util.IconUtil;
import com.intellij.util.ui.JBUI.Borders;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.MatteBorder;

public class EastPanel extends NorthPanelPart {
   private final List<AuthenticationService.AuthenticationListener> userInfoRefreshedListeners = new ArrayList<>();
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);

   public EastPanel(NorthPanelVisualisationMode visualisationMode) {
      this.setLayout(new FlowLayout(0, 0, 0));
      this.visualizationMap.put(NorthPanelVisualisationMode.TASK_SELECTION, new EastPanel.TaskSelectionPanel());
      this.visualizationMap.put(NorthPanelVisualisationMode.TASK_SOLVING, new EastPanel.TaskSolvingPanel());
      this.visualizationMap.put(NorthPanelVisualisationMode.DEBUG, new EastPanel.DebugPanel());
      this.visualizationMap.put(NorthPanelVisualisationMode.PREPARATION, new EastPanel.PreparationPanel());

      for (NorthPanelVisualisationMode northPanelVisualisationMode : this.visualizationMap.keySet()) {
         this.visualizationMap.get(northPanelVisualisationMode).setVisible(visualisationMode == northPanelVisualisationMode);
         this.add(this.visualizationMap.get(northPanelVisualisationMode));
      }
   }

   private JPanel getMyInfoPanel() {
      JPanel myInfoPanel = new JPanel();
      BoxLayout boxLayout = new BoxLayout(myInfoPanel, 1);
      myInfoPanel.setLayout(boxLayout);
      JLabel avatarLabel = new JLabel();
      avatarLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getUserAvatar()));
      avatarLabel.setAlignmentX(0.5F);
      ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).registerUserAvatarLabel(avatarLabel);
      String fullUserName = DisplayName.orFallback(this.settings.getUserDisplayName());
      String userDisplayName = this.getPresentableUserName(fullUserName);
      JLabel userNameLabel = new JLabel(userDisplayName);
      if (!fullUserName.equals(userDisplayName)) {
         myInfoPanel.setToolTipText(fullUserName);
      }

      userNameLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getSettingsOptions()));
      userNameLabel.setAlignmentX(0.5F);
      userNameLabel.setHorizontalTextPosition(2);
      userNameLabel.setFont(this.getFont().deriveFont(12.0F));
      userNameLabel.setForeground(PluginColorUtil.NORTH_PANEL_FOREGROUND_2);
      AuthenticationService authenticationService = (AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class);
      AuthenticationService.AuthenticationListener userInfoRefreshedListener = () -> {
         avatarLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getUserAvatar()));
         avatarLabel.repaint();
         String displayName = this.settings.getUserDisplayName();
         this.LOG.log(Level.INFO, "Profile panel notified, display name is " + (displayName == null ? "NULL" : "present"));
         String freshFull = DisplayName.orFallback(displayName);
         displayName = this.getPresentableUserName(freshFull);
         userNameLabel.setText(displayName);
         myInfoPanel.setToolTipText(freshFull.equals(displayName) ? null : freshFull);
         userNameLabel.repaint();
      };
      this.userInfoRefreshedListeners.add(userInfoRefreshedListener);
      authenticationService.addUserInfoRefreshedListener(userInfoRefreshedListener);
      myInfoPanel.add(Box.createRigidArea(new Dimension(0, 7)));
      myInfoPanel.add(avatarLabel);
      myInfoPanel.add(Box.createRigidArea(new Dimension(0, 6)));
      myInfoPanel.add(userNameLabel);
      myInfoPanel.add(Box.createRigidArea(new Dimension(0, 7)));
      myInfoPanel.setPreferredSize(new Dimension(78, 64));
      myInfoPanel.addMouseListener(new PluginMouseAdapter());
      myInfoPanel.addMouseListener(PanelClick.onPopup(() -> {
         SynchronizeManager.getInstance().refreshUnreadCountersForPopup();
         PluginPopupFactory popupFactory = PluginPopupFactory.getInstance();
         JBPopup settingsTooltip = popupFactory.createSettingsTooltip();
         ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).setActivePopup(settingsTooltip);
         PopupShow.later(settingsTooltip, popup -> {
            Point point = RelativePoint.getSouthWestOf(myInfoPanel).getScreenPoint();
            point.y += 5;
            point.x = (int)(point.x - (popup.getContent().getPreferredSize().getWidth() - myInfoPanel.getPreferredSize().getWidth()));
            return new RelativePoint(point);
         }, myInfoPanel);
      }));
      return myInfoPanel;
   }

   private String getPresentableUserName(String displayName) {
      if (displayName.length() > 6) {
         String firstWord = displayName.split(" ")[0];
         return DisplayName.shortened(firstWord, 6);
      } else {
         return displayName;
      }
   }

   private class DebugPanel extends EastPanel.StandardEastPanel {
      public DebugPanel() {
         super(NorthPanelVisualisationMode.DEBUG);
      }
   }

   private class PreparationPanel extends EastPanel.StandardEastPanel {
      public PreparationPanel() {
         super(NorthPanelVisualisationMode.PREPARATION);
      }
   }

   private class StandardEastPanel extends JPanel {
      public StandardEastPanel(NorthPanelVisualisationMode visualisationMode) {
         Color bgColor = visualisationMode.getEastBackgroundColor();
         Color borderColor = visualisationMode.getEastBorderColor();
         this.setBackground(bgColor);
         this.setLayout(new FlowLayout(0, 0, 0));
         MatteBorder matteBorder = BorderFactory.createMatteBorder(0, 1, 0, 0, borderColor);
         if (visualisationMode.isAuthorized()) {
            JPanel myInfoPanel = EastPanel.this.getMyInfoPanel();
            myInfoPanel.setBorder(matteBorder);
            myInfoPanel.setBackground(bgColor);
            this.add(myInfoPanel);
         }

         UserSettingsService userSettingsService = (UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class);
         ToggleDayNightButton toggleButton = new ToggleDayNightButton(userSettingsService.getUserSettings().isLightTheme());
         ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).registerToggleDayNightButton(toggleButton);
         toggleButton.setBackground(bgColor);
         JPanel toggleContainer = new JPanel();
         toggleContainer.setBackground(bgColor);
         CompoundBorder compoundBorder = BorderFactory.createCompoundBorder(matteBorder, Borders.empty(2, 9));
         toggleContainer.setBorder(compoundBorder);
         toggleContainer.add(toggleButton);
         this.add(toggleContainer);
      }
   }

   private class TaskSelectionPanel extends EastPanel.StandardEastPanel {
      public TaskSelectionPanel() {
         super(NorthPanelVisualisationMode.TASK_SELECTION);
      }
   }

   private class TaskSolvingPanel extends EastPanel.StandardEastPanel {
      public TaskSolvingPanel() {
         super(NorthPanelVisualisationMode.TASK_SOLVING);
      }
   }
}
