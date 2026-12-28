package com.homework.plugin.component;

import com.homework.plugin.northpanel.PluginMouseAdapter;
import com.homework.plugin.service.UserSettingsService;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.user.settings.UserSettings;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.util.IconUtil;
import com.intellij.util.ui.JBUI.Borders;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.event.MouseEvent;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

public class ToggleDayNightButton extends JPanel {
   private boolean isLight;
   private final Image bg = PluginImageUtil.getDayNightToggleButtonBg();
   private final Image button = PluginImageUtil.getDayNightToggleButton();
   private final ToggleDayNightButton.TrueFalseButton moon;
   private final ToggleDayNightButton.TrueFalseButton sun;

   public ToggleDayNightButton(boolean isLight) {
      this.isLight = isLight;
      this.setLayout(new BorderLayout(0, 0));
      this.setBorder(Borders.empty(2));
      this.setPreferredSize(new Dimension(26, 51));
      ButtonGroup trueFalseButtonGroup = new ButtonGroup();
      Image moonIcon = PluginImageUtil.getDayNightToggleButtonMoon();
      this.moon = new ToggleDayNightButton.TrueFalseButton(moonIcon);
      this.moon.addActionListener(actionEvent -> this.setLight(false));
      Image sunIcon = PluginImageUtil.getDayNightToggleButtonSun();
      this.sun = new ToggleDayNightButton.TrueFalseButton(sunIcon);
      this.sun.addActionListener(actionEvent -> this.setLight(true));
      if (isLight) {
         this.sun.setSelected(true);
      } else {
         this.moon.setSelected(true);
      }

      trueFalseButtonGroup.add(this.moon);
      trueFalseButtonGroup.add(this.sun);
      this.add(this.moon, "North");
      this.add(this.sun, "South");
   }

   public boolean getLight() {
      return this.isLight;
   }

   public void setLight(boolean light) {
      this.isLight = light;
      this.repaint();
      UserSettings userSettings = ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings();
      userSettings.setLightTheme(light);
      ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).applyUserSettings(userSettings);
   }

   public void revalidateSettings() {
      this.isLight = ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().isLightTheme();
      if (this.isLight) {
         this.sun.setSelected(true);
      } else {
         this.moon.setSelected(true);
      }
   }

   @Override
   public void paint(Graphics g) {
      super.paint(g);
      g.drawImage(this.bg, 0, 0, null);
      super.paintChildren(g);
   }

   private class TrueFalseButton extends JToggleButton {
      private final Image buttonIcon;

      public TrueFalseButton(Image buttonIcon) {
         this.buttonIcon = buttonIcon;
         this.setContentAreaFilled(false);
         this.setFocusPainted(false);
         this.setBorderPainted(false);
         this.setPreferredSize(new Dimension(21, 21));
         this.setBorder(Borders.empty());
         this.setOpaque(false);
         this.setIcon(IconUtil.createImageIcon(buttonIcon));
         this.addMouseListener(new PluginMouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
               if (!TrueFalseButton.this.isSelected()) {
                  super.mouseEntered(e);
               }
            }
         });
      }

      @Override
      public void paint(Graphics g) {
         if (this.isSelected()) {
            g.drawImage(ToggleDayNightButton.this.button, 0, 0, null);
            g.drawImage(this.buttonIcon, 3, 3, null);
         } else {
            Graphics2D g2 = (Graphics2D)g;
            float alpha = 0.5F;
            AlphaComposite alcom = AlphaComposite.getInstance(3, alpha);
            g2.setComposite(alcom);
            g2.drawImage(this.buttonIcon, 3, 3, null);
            g2.dispose();
         }
      }
   }
}
