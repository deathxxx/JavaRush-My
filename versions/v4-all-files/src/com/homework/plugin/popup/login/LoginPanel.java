package com.homework.plugin.popup.login;

import com.homework.plugin.component.DialogButton;
import com.homework.plugin.northpanel.PluginMouseAdapter;
import com.homework.plugin.popup.PopupContent;
import com.homework.plugin.service.AuthenticationService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.util.IconUtil;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.LineBorder;

public class LoginPanel extends PopupContent {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final AuthenticationService authenticationService = (AuthenticationService)ApplicationManager.getApplication()
      .getService(AuthenticationService.class);
   private JPasswordField secretKeyField;

   public LoginPanel() {
      this.setPreferredSize(new Dimension(348, 318));
      BoxLayout boxLayout = new BoxLayout(this, 1);
      this.setLayout(boxLayout);
      JLabel tittleLabel = new JLabel();
      tittleLabel.setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("login.account"));
      tittleLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getLoginLogo()));
      tittleLabel.setForeground(PluginColorUtil.POPUP_FONT_2);
      tittleLabel.setFont(Fonts.label().deriveFont(1, 16.0F));
      tittleLabel.setAlignmentX(0.5F);
      tittleLabel.setBorder(Borders.emptyTop(16));
      JPanel inputPanel = this.createInputPanel();
      inputPanel.setAlignmentX(0.5F);
      inputPanel.setPreferredSize(new Dimension(348, 148));
      JPanel buttonsPanel = this.createButtonsPanel();
      buttonsPanel.setPreferredSize(new Dimension(348, 92));
      buttonsPanel.setAlignmentX(0.5F);
      this.add(tittleLabel);
      this.add(inputPanel);
      this.add(buttonsPanel);
      this.setBackground(PluginColorUtil.POPUP_BG);
   }

   public JPasswordField getSecretKeyField() {
      return this.secretKeyField;
   }

   private JPanel createButtonsPanel() {
      int gap = 16;
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      JPanel buttonsPanel = new JPanel(new FlowLayout(0, gap, gap));
      DialogButton cancelButton = new DialogButton(localizer.getString("button.cancel"), false, 142, 40, 20);
      cancelButton.onClick(this.pluginRegistry::cancelActivePopup);
      DialogButton enterButton = new DialogButton(localizer.getString("button.login"), true, 142, 40, 20);
      enterButton.onClick(this::submitKey);
      buttonsPanel.add(cancelButton);
      buttonsPanel.add(enterButton);
      buttonsPanel.setBorder(Borders.empty(24 - gap));
      buttonsPanel.setBackground(PluginColorUtil.POPUP_BG);
      return buttonsPanel;
   }

   private void submitKey() {
      String secretKey = new String(this.secretKeyField.getPassword());
      if (this.authenticationService.loginWithSecretKey(secretKey)) {
         this.pluginRegistry.closeActivePopup(null);
      }
   }

   private JPanel createInputPanel() {
      final PluginPropertiesService propertiesService = (PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class);
      JPanel inputPanel = new JPanel();
      BoxLayout boxLayout = new BoxLayout(inputPanel, 1);
      inputPanel.setLayout(boxLayout);
      inputPanel.setBackground(PluginColorUtil.POPUP_BG);
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      JLabel projectLabel = new JLabel(localizer.getString("login.project"));
      projectLabel.setFont(Fonts.label().deriveFont(12.0F));
      projectLabel.setForeground(PluginColorUtil.POPUP_FONT_3);
      projectLabel.setAlignmentX(0.0F);
      projectLabel.setBorder(Borders.empty(13, 0, 5, 0));
      JTextField projectInput = new LoginPanel.PluginTextField(propertiesService.getProperty("product.title"));
      projectInput.setForeground(PluginColorUtil.POPUP_FONT);
      projectInput.setFont(Fonts.label().deriveFont(13.0F));
      projectInput.setPreferredSize(new Dimension(300, 44));
      projectInput.setAlignmentX(0.0F);
      projectInput.setBackground(inputPanel.getBackground());
      projectInput.setEditable(false);
      JLabel secretKeyLabel = new JLabel(localizer.getString("login.key"));
      JLabel infoSign = new JLabel("\ud83d\udec8 " + localizer.getString("login.key.where"));
      infoSign.setToolTipText(localizer.getString("login.key.where"));
      infoSign.addMouseListener(new PluginMouseAdapter() {
         @Override
         public void mousePressed(MouseEvent e) {
            BrowserUtil.browse("https://" + propertiesService.getProperty("host") + "/settings/security");
            super.mousePressed(e);
         }
      });
      secretKeyLabel.setFont(Fonts.label().deriveFont(12.0F));
      secretKeyLabel.setForeground(PluginColorUtil.POPUP_FONT_3);
      secretKeyLabel.setBorder(Borders.emptyRight(5));
      infoSign.setFont(Fonts.label().deriveFont(14.0F));
      infoSign.setForeground(PluginColorUtil.POPUP_FONT_3);
      JPanel secretContainer = new JPanel(new FlowLayout(0, 0, 0));
      secretContainer.setAlignmentX(0.0F);
      secretContainer.setBackground(PluginColorUtil.POPUP_BG);
      secretContainer.setBorder(Borders.empty(13, 0, 5, 0));
      secretContainer.add(secretKeyLabel);
      secretContainer.add(infoSign);
      JPanel secretKeyInput = new LoginPanel.PluginSecretKeyField("");
      secretKeyInput.setForeground(PluginColorUtil.POPUP_FONT);
      secretKeyInput.setFont(Fonts.label().deriveFont(13.0F));
      secretKeyInput.setPreferredSize(new Dimension(300, 44));
      secretKeyInput.setAlignmentX(0.0F);
      secretKeyInput.setBackground(inputPanel.getBackground());
      inputPanel.add(projectLabel);
      inputPanel.add(projectInput);
      inputPanel.add(secretContainer);
      inputPanel.add(secretKeyInput);
      inputPanel.setBorder(Borders.empty(0, 24));
      return inputPanel;
   }

   private static class InputFieldsBorder extends LineBorder {
      private final int myArcSize;

      public InputFieldsBorder(int arcSize, int thickness) {
         super(PluginColorUtil.INPUT_FIELD_BORDER, thickness);
         this.myArcSize = arcSize;
      }

      @Override
      public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
         Graphics2D g2 = (Graphics2D)g;
         g2.setColor(PluginColorUtil.INPUT_FIELD_BG);
         g2.fillRoundRect(x, y, width - 1, height - 1, this.myArcSize, this.myArcSize);
         g2.setColor(this.lineColor);

         for (int i = 0; i < this.thickness; i++) {
            g2.drawRoundRect(x + i, y + i, width - i - i - 1, height - i - i - 1, this.myArcSize, this.myArcSize);
         }
      }
   }

   private class PluginSecretKeyField extends JPanel {
      public PluginSecretKeyField(String text) {
         this.setLayout(new BorderLayout(0, 0));
         this.setBorder(new LoginPanel.InputFieldsBorder(16, 1));
         this.setOpaque(false);
         final JPasswordField jPasswordField = new JPasswordField(text);
         jPasswordField.addActionListener(event -> LoginPanel.this.submitKey());
         jPasswordField.setPreferredSize(new Dimension(260, 44));
         jPasswordField.setBorder(Borders.empty());
         jPasswordField.setBackground(PluginColorUtil.INPUT_FIELD_BG);
         jPasswordField.setOpaque(false);
         LoginPanel.this.secretKeyField = jPasswordField;
         JLabel showHideLabel = new JLabel(IconUtil.createImageIcon(PluginImageUtil.getLoginEye()));
         showHideLabel.setBorder(Borders.emptyRight(8));
         showHideLabel.addMouseListener(new PluginMouseAdapter());
         showHideLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
               super.mousePressed(e);
               jPasswordField.setEchoChar('\u0000');
            }

            @Override
            public void mouseReleased(MouseEvent e) {
               super.mouseReleased(e);
               jPasswordField.setEchoChar('•');
            }
         });
         this.add(jPasswordField, "West");
         this.add(showHideLabel, "East");
      }

      @Override
      public void paint(Graphics g) {
         super.paint(g);
         super.paintComponent(g);
      }
   }

   private static class PluginTextField extends JTextField {
      public PluginTextField(String text) {
         super(text);
         this.setBorder(new LoginPanel.InputFieldsBorder(16, 1));
         this.setOpaque(false);
      }

      @Override
      public void paint(Graphics g) {
         super.paint(g);
         super.paintComponent(g);
      }
   }
}
