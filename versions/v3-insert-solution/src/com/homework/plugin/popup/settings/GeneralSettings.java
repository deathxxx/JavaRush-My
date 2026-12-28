package com.homework.plugin.popup.settings;

import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.northpanel.PluginMouseAdapter;
import com.homework.plugin.popup.HoverableMenuItem;
import com.homework.plugin.popup.PluginPopupFactory;
import com.homework.plugin.popup.PopupContent;
import com.homework.plugin.service.AuthenticationService;
import com.homework.plugin.service.IdeaInterfaceService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.SocialService;
import com.homework.plugin.service.synchronizer.SynchronizeManager;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.DisplayName;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.util.IconUtil;
import com.intellij.util.ui.JBEmptyBorder;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.border.Border;

public class GeneralSettings extends PopupContent {
   private static final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private static final SocialService socialService = (SocialService)ApplicationManager.getApplication().getService(SocialService.class);
   private static final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final Color bgColor = PluginColorUtil.POPUP_BG;

   public GeneralSettings() {
      BoxLayout boxLayout = new BoxLayout(this, 1);
      this.setLayout(boxLayout);
      this.setBackground(this.bgColor);
      this.add(new GeneralSettings.Header());
      JSeparator jSeparator = new JSeparator();
      Color separatorColor = PluginColorUtil.POPUP_SEPARATOR;
      jSeparator.setForeground(separatorColor);
      this.add(jSeparator);
      this.add(new GeneralSettings.Body1());
      JSeparator jSeparator2 = new JSeparator();
      jSeparator2.setForeground(separatorColor);
      this.add(jSeparator2);
      this.add(new GeneralSettings.Body2());
      JSeparator jSeparator3 = new JSeparator();
      jSeparator3.setForeground(separatorColor);
      this.add(jSeparator3);
      this.add(new GeneralSettings.Footer());
   }

   private static class ActiveLabelBroder implements Border {
      private final boolean paintImage;

      private ActiveLabelBroder(boolean paintImage) {
         this.paintImage = paintImage;
      }

      @Override
      public void paintBorder(Component component, Graphics graphics, int i, int i1, int i2, int i3) {
         if (this.paintImage) {
            Image unreadImage = PluginImageUtil.getSettingsUnread();
            graphics.drawImage(unreadImage, i2 - unreadImage.getWidth(null), 3 + this.getBorderInsets(component).top, null);
         }
      }

      @Override
      public Insets getBorderInsets(Component component) {
         return JBUI.insets(6, 16, 6, 11);
      }

      @Override
      public boolean isBorderOpaque() {
         return false;
      }
   }

   private class Body1 extends JPanel {
      public Body1() {
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         this.setLayout(new BoxLayout(this, 1));
         this.setBorder(Borders.empty(7, 0));
         this.setBackground(GeneralSettings.this.bgColor);
         final String host = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("host");
         String opensSite = String.format(localizer.getString("settings.opens.site"), host);
         JLabel messages = new JLabel(localizer.getString("settings.messages") + " ↗");
         messages.setFont(Fonts.label().deriveFont(13.0F));
         messages.setForeground(PluginColorUtil.POPUP_FONT);
         messages.setBorder(new GeneralSettings.ActiveLabelBroder(GeneralSettings.socialService.hasUnreadMessages()));
         messages.setBackground(GeneralSettings.this.bgColor);
         HoverableMenuItem messagesContainer = new HoverableMenuItem(new PluginMouseAdapter(), new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
               super.mousePressed(e);
               BrowserUtil.browse("https://" + host + "/dialogues");
            }
         });
         messagesContainer.setToolTipText(opensSite);
         messagesContainer.add(messages);
         JLabel notifications = new JLabel(localizer.getString("settings.notifications") + " ↗");
         notifications.setFont(Fonts.label().deriveFont(13.0F));
         notifications.setForeground(PluginColorUtil.POPUP_FONT);
         notifications.setBorder(new GeneralSettings.ActiveLabelBroder(GeneralSettings.socialService.hasUnreadNotifications()));
         notifications.setBackground(GeneralSettings.this.bgColor);
         HoverableMenuItem notificationsContainer = new HoverableMenuItem(new PluginMouseAdapter(), new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
               super.mousePressed(e);
               BrowserUtil.browse("https://" + host + "/dialogues/notices");
            }
         });
         notificationsContainer.setToolTipText(opensSite);
         notificationsContainer.add(notifications);
         JLabel settings = new JLabel(localizer.getString("settings.settings"));
         settings.setFont(Fonts.label().deriveFont(13.0F));
         settings.setForeground(PluginColorUtil.POPUP_FONT);
         settings.setBorder(Borders.empty(6, 16, 6, 0));
         settings.setBackground(GeneralSettings.this.bgColor);
         HoverableMenuItem settingsContainer = new HoverableMenuItem(new PluginMouseAdapter(), new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
               JBPopup advancedSettingsPopup = PluginPopupFactory.getInstance().createAdvancedSettingsPopup();
               GeneralSettings.pluginRegistry.setActivePopup(advancedSettingsPopup);
               advancedSettingsPopup.showInFocusCenter();
            }
         });
         settingsContainer.add(settings);
         this.add(messagesContainer);
         this.add(notificationsContainer);
         this.add(settingsContainer);
         this.setAlignmentX(0.0F);
      }
   }

   private class Body2 extends JPanel {
      public Body2() {
         final LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         this.setLayout(new BoxLayout(this, 1));
         JBEmptyBorder empty = Borders.empty(7, 0);
         this.setBorder(empty);
         this.setBackground(GeneralSettings.this.bgColor);
         JLabel turnOff = new JLabel(localizer.getString("settings.disable"));
         turnOff.setFont(Fonts.label().deriveFont(13.0F));
         turnOff.setForeground(PluginColorUtil.POPUP_FONT);
         turnOff.setBorder(Borders.empty(6, 16, 6, 0));
         turnOff.setBackground(GeneralSettings.this.bgColor);
         HoverableMenuItem turnOffContainer = new HoverableMenuItem(
            new PluginMouseAdapter(),
            new MouseAdapter() {
               @Override
               public void mousePressed(MouseEvent e) {
                  ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).closeActivePopup(e);
                  int answer = Messages.showYesNoDialog(
                     localizer.getString("plugin.disable"),
                     localizer.getString("plugin.disable.title"),
                     localizer.getString("button.yes"),
                     localizer.getString("button.no"),
                     new ImageIcon(PluginImageUtil.getNorthPanelLogo())
                  );
                  if (answer == 0) {
                     ((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).logout();
                     ((IdeaInterfaceService)ApplicationManager.getApplication().getService(IdeaInterfaceService.class)).disablePluginInterface();
                     ((IdeaInterfaceService)ApplicationManager.getApplication().getService(IdeaInterfaceService.class)).disablePlugin();
                  }
               }
            }
         );
         turnOffContainer.add(turnOff);
         JLabel pluginMenu = new JLabel(localizer.getString("settings.plugin.menu"));
         pluginMenu.setFont(Fonts.label().deriveFont(13.0F));
         pluginMenu.setForeground(PluginColorUtil.POPUP_FONT);
         pluginMenu.setBorder(Borders.empty(6, 16, 6, 0));
         pluginMenu.setBackground(GeneralSettings.this.bgColor);
         HoverableMenuItem pluginMenuContainer = new HoverableMenuItem(new PluginMouseAdapter(), new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
               ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).closeActivePopup(e);
               Project project = null;
               Project currentProject = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
               if (currentProject != null && !currentProject.isDisposed()) {
                  project = currentProject;
               } else {
                  Project[] openProjects = ProjectManager.getInstance().getOpenProjects();
                  if (openProjects.length > 0) {
                     project = openProjects[0];
                  }
               }

               ShowSettingsUtil.getInstance().showSettingsDialog(project, "Plugins");
            }
         });
         pluginMenuContainer.add(pluginMenu);
         JLabel refreshLabel = new JLabel(localizer.getString("settings.synchronize"));
         refreshLabel.setFont(Fonts.label().deriveFont(13.0F));
         refreshLabel.setForeground(PluginColorUtil.POPUP_FONT);
         refreshLabel.setBorder(Borders.empty(6, 16, 6, 0));
         refreshLabel.setBackground(GeneralSettings.this.bgColor);
         HoverableMenuItem refreshContainer = new HoverableMenuItem(
            new PluginMouseAdapter(),
            new MouseAdapter() {
               @Override
               public void mousePressed(MouseEvent e) {
                  ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).closeActivePopup(e);
                  int answer = Messages.showYesNoDialog(
                     localizer.getString("tasks.synchronization"),
                     localizer.getString("tasks.synchronization.title"),
                     localizer.getString("button.yes"),
                     localizer.getString("button.no"),
                     new ImageIcon(PluginImageUtil.getNorthPanelLogo())
                  );
                  if (answer == 0) {
                     SynchronizeManager.getInstance()
                        .synchronizeTasksManually(
                           succeeded -> {
                              if (succeeded) {
                                 PluginNotifications.inform(
                                    localizer.getString("tasks.synchronization.completed.title"), localizer.getString("tasks.synchronization.completed")
                                 );
                              } else {
                                 PluginNotifications.warn(
                                    localizer.getString("tasks.synchronization.failed.title"), localizer.getString("tasks.synchronization.failed")
                                 );
                              }
                           }
                        );
                  }
               }
            }
         );
         refreshContainer.add(refreshLabel);
         this.add(turnOffContainer);
         this.add(pluginMenuContainer);
         this.add(refreshContainer);
         this.setAlignmentX(0.0F);
      }
   }

   private class Footer extends JPanel {
      public Footer() {
         final LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         this.setLayout(new BoxLayout(this, 1));
         JBEmptyBorder empty = Borders.empty(7, 0);
         this.setBorder(empty);
         this.setBackground(GeneralSettings.this.bgColor);
         JLabel exitLabel = new JLabel(localizer.getString("settings.logout"));
         exitLabel.setFont(Fonts.label().deriveFont(13.0F));
         exitLabel.setForeground(PluginColorUtil.POPUP_FONT);
         exitLabel.setBorder(Borders.empty(6, 16, 6, 0));
         exitLabel.setBackground(GeneralSettings.this.bgColor);
         HoverableMenuItem exitContainer = new HoverableMenuItem(
            new PluginMouseAdapter(),
            new MouseAdapter() {
               @Override
               public void mousePressed(MouseEvent e) {
                  ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).closeActivePopup(e);
                  int answer = Messages.showYesNoDialog(
                     localizer.getString("plugin.logout"),
                     localizer.getString("plugin.logout.title"),
                     localizer.getString("button.yes"),
                     localizer.getString("button.no"),
                     new ImageIcon(PluginImageUtil.getNorthPanelLogo())
                  );
                  if (answer == 0) {
                     ((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).logout();
                  }
               }
            }
         );
         exitContainer.add(exitLabel);
         this.add(exitContainer);
         this.setAlignmentX(0.0F);
      }
   }

   private class Header extends JPanel {
      public Header() {
         MeProfile meProfile = GeneralSettings.settings.getMeProfile();
         if (!Objects.isNull(meProfile)) {
            this.setLayout(new FlowLayout(0, 0, 0));
            JBEmptyBorder empty = Borders.empty(16, 16, 8, 16);
            this.setBorder(empty);
            this.setBackground(GeneralSettings.this.bgColor);
            JPanel leftSide = new JPanel();
            leftSide.setBackground(GeneralSettings.this.bgColor);
            leftSide.setBorder(Borders.empty());
            leftSide.setLayout(new BoxLayout(leftSide, 1));
            JLabel avatar = new JLabel(IconUtil.createImageIcon(PluginImageUtil.getUserBigAvatar()));
            GeneralSettings.pluginRegistry.registerUserBigAvatarLabel(avatar);
            avatar.setBorder(Borders.empty(0, 12));
            leftSide.add(avatar);
            this.add(leftSide);
            JPanel rightSide = new JPanel();
            rightSide.setBackground(GeneralSettings.this.bgColor);
            rightSide.setBorder(Borders.empty(0, 8, 0, 16));
            rightSide.setLayout(new BoxLayout(rightSide, 1));
            String displayName = DisplayName.shortened(meProfile.displayName, 18);
            JLabel nameLabel = new JLabel(displayName);
            nameLabel.setFont(Fonts.label().deriveFont(13.0F));
            nameLabel.setHorizontalAlignment(2);
            nameLabel.setForeground(PluginColorUtil.POPUP_FONT);
            JPanel namePanel = new JPanel();
            namePanel.setLayout(new FlowLayout(0, 0, 0));
            namePanel.setBorder(Borders.empty());
            namePanel.setBackground(GeneralSettings.this.bgColor);
            namePanel.add(nameLabel);
            rightSide.add(namePanel);
            String level = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("settings.level");
            JLabel levelLabel = new JLabel(meProfile.level + " " + level + (meProfile.city == null ? "" : ", " + meProfile.city));
            levelLabel.setFont(Fonts.label().deriveFont(11.0F));
            levelLabel.setBorder(Borders.emptyTop(0));
            levelLabel.setHorizontalAlignment(2);
            levelLabel.setForeground(PluginColorUtil.POPUP_FONT_4);
            JPanel levelPanel = new JPanel();
            levelPanel.setLayout(new FlowLayout(0, 0, 0));
            levelPanel.setBorder(Borders.empty());
            levelPanel.setBackground(GeneralSettings.this.bgColor);
            levelPanel.add(levelLabel);
            rightSide.add(levelPanel);
            JLabel subscriptionLabel = new JLabel();
            subscriptionLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getSettingsSubscription(GeneralSettings.settings.getMeProfile())));
            subscriptionLabel.setBorder(Borders.empty(8, 0, 4, 0));
            JPanel subscriptionPanel = new JPanel(new FlowLayout(0, 0, 0));
            subscriptionPanel.setBorder(Borders.empty());
            subscriptionPanel.setBackground(GeneralSettings.this.bgColor);
            subscriptionPanel.add(subscriptionLabel);
            rightSide.add(subscriptionPanel);
            JPanel iconsPanel = new JPanel();
            iconsPanel.setBackground(GeneralSettings.this.bgColor);
            iconsPanel.setLayout(new FlowLayout(0, 0, 0));
            iconsPanel.setBorder(Borders.emptyTop(5));
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            JLabel darkMatter = new JLabel();
            darkMatter.setIcon(IconUtil.createImageIcon(PluginImageUtil.getSettingsDarkMatter()));
            darkMatter.setText("x" + meProfile.blackMatter);
            darkMatter.setToolTipText(localizer.getString("profile.dark.matter"));
            darkMatter.setFont(Fonts.label().deriveFont(1, 10.0F));
            darkMatter.setForeground(PluginColorUtil.POPUP_FONT_4);
            JLabel score = new JLabel();
            score.setIcon(IconUtil.createImageIcon(PluginImageUtil.getSettingsScoreImage()));
            score.setText("x" + meProfile.rating);
            score.setToolTipText(localizer.getString("profile.rating"));
            score.setBorder(Borders.emptyLeft(8));
            score.setFont(Fonts.label().deriveFont(1, 10.0F));
            score.setForeground(PluginColorUtil.POPUP_FONT_4);
            iconsPanel.add(darkMatter);
            iconsPanel.add(score);
            rightSide.add(iconsPanel);
            this.add(rightSide);
            this.setAlignmentX(0.0F);
         }
      }
   }
}
