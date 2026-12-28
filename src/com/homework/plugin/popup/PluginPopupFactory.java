package com.homework.plugin.popup;

import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.popup.condition.TaskPreview;
import com.homework.plugin.popup.help.Help;
import com.homework.plugin.popup.login.LoginPanel;
import com.homework.plugin.popup.settings.AdvancedSettings;
import com.homework.plugin.popup.settings.GeneralSettings;
import com.homework.plugin.popup.solved.TaskSolved;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.util.PopupShow;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.openapi.ui.popup.JBPopupListener;
import com.intellij.openapi.ui.popup.LightweightWindowEvent;
import com.intellij.ui.ColorUtil;
import com.intellij.ui.JBColor;
import com.intellij.util.ui.JBUI;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D.Double;
import java.util.Objects;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.PopupFactory;
import javax.swing.border.Border;
import org.jetbrains.annotations.NotNull;

public class PluginPopupFactory extends PopupFactory {
   private static PluginPopupFactory instance;

   private PluginPopupFactory() {
   }

   public static PluginPopupFactory getInstance() {
      if (Objects.isNull(instance)) {
         instance = new PluginPopupFactory();
      }

      return instance;
   }

   public JBPopup createHelpTooltip() {
      Help help = new Help();
      return this.wrapTooltip(help);
   }

   public JBPopup createSettingsTooltip() {
      GeneralSettings generalSettings = new GeneralSettings();
      return this.wrapTooltip(generalSettings);
   }

   public JBPopup createAdvancedSettingsPopup() {
      AdvancedSettings advancedSettings = new AdvancedSettings();
      return this.wrapPopup(advancedSettings);
   }

   public JBPopup createTaskPreviewPopup(Task task) {
      TaskPreview taskPreview = new TaskPreview(task);
      return this.wrapPopup(taskPreview);
   }

   public JBPopup createTaskSolvedPopup(Task task, TaskRunResult.TaskValidationResult validationResult) {
      return this.createTaskSolvedPopup(task, validationResult, true);
   }

   public JBPopup createTaskSolvedPopup(Task task, TaskRunResult.TaskValidationResult validationResult, boolean studentIsHere) {
      TaskSolved taskSolved = new TaskSolved(task, validationResult, studentIsHere);
      return this.wrapPopup(taskSolved);
   }

   public JBPopup createLoginPopup() {
      LoginPanel loginPanel = new LoginPanel();
      return this.wrapPopup(loginPanel, loginPanel.getSecretKeyField());
   }

   public void showLoginPopup() {
      JBPopup loginPopup = this.createLoginPopup();
      loginPopup.setRequestFocus(true);
      ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).setActivePopup(loginPopup);
      PopupShow.later(loginPopup, JBPopup::showInFocusCenter);
   }

   public void showLoginPopup(Component over) {
      JBPopup loginPopup = this.createLoginPopup();
      loginPopup.setRequestFocus(true);
      ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).setActivePopup(loginPopup);
      PopupShow.later(loginPopup, popup -> {
         if (over != null && over.isShowing()) {
            popup.showInCenterOf(over);
         } else {
            popup.showInFocusCenter();
         }
      });
   }

   private JBPopup wrapPopup(PopupContent jPanel) {
      return this.wrapPopup(jPanel, jPanel);
   }

   private JBPopup wrapPopup(PopupContent jPanel, JComponent focusOn) {
      jPanel.setBorder(new PluginPopupFactory.PopupRoundedBorder());
      return JBPopupFactory.getInstance()
         .createComponentPopupBuilder(jPanel, focusOn)
         .setModalContext(true)
         .setFocusable(true)
         .setCancelOnClickOutside(false)
         .setCancelOnOtherWindowOpen(false)
         .setCancelOnWindowDeactivation(false)
         .setShowBorder(false)
         .setMovable(false)
         .setMaskProvider(dimension -> new Double(0.0, 0.0, jPanel.getWidth(), jPanel.getHeight(), 20.0, 20.0))
         .createPopup();
   }

   private JBPopup wrapTooltip(PopupContent jPanel) {
      jPanel.setBorder(new PluginPopupFactory.PopupRoundedBorder());
      return JBPopupFactory.getInstance()
         .createComponentPopupBuilder(jPanel, jPanel)
         .setModalContext(true)
         .setFocusable(true)
         .setCancelOnClickOutside(true)
         .setCancelOnOtherWindowOpen(true)
         .setCancelOnWindowDeactivation(true)
         .setMovable(false)
         .setShowBorder(false)
         .setMaskProvider(dimension -> new Double(0.0, 0.0, jPanel.getWidth(), jPanel.getHeight(), 20.0, 20.0))
         .createPopup();
   }

   public static class PopupBorder implements Border {
      private Insets insets;
      private final int arcSize = 20;

      public PopupBorder(int top, int left, int bottom, int right) {
         this.insets = JBUI.insets(top, left, bottom, right);
      }

      @Override
      public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
         int verticalOffset = 8;
         Color borderColor = ColorUtil.fromHex("#606568");
         g.setColor(borderColor);
         g.drawLine(x, y, x + width, y);
         this.drawLeftTopPolyLine(g, x, y);
         this.drawRightTopPolyLine(g, width, y);
         if (g instanceof Graphics2D g2d) {
            Color color1 = borderColor;
            Color color2 = c.getBackground();
            GradientPaint gradientPaint = new GradientPaint(0.0F, verticalOffset, color1, 2.0F, verticalOffset + height / 5, color2);
            g2d.setPaint(gradientPaint);
            g2d.drawLine(x, verticalOffset, x, verticalOffset + height / 5);
            gradientPaint = new GradientPaint(width - 2, verticalOffset, color1, width - 2, verticalOffset + height / 5, color2);
            g2d.setPaint(gradientPaint);
            g2d.drawLine(x + width - 1, verticalOffset, x + width - 1, verticalOffset + height / 5);
         } else {
            g.drawLine(x, y, x, y + height);
            g.drawLine(x + width - 1, y, x + width - 1, y + height);
         }
      }

      @Override
      public Insets getBorderInsets(Component component) {
         return this.insets;
      }

      @Override
      public boolean isBorderOpaque() {
         return false;
      }

      public void drawLeftTopPolyLine40(Graphics g, int x, int y) {
         int[] pointX = new int[18];
         int[] pointY = new int[18];
         pointX[0] = x + 1;
         pointY[0] = y + 17;
         pointX[1] = pointX[0];
         pointY[1] = pointY[0] - 4;
         pointX[2] = pointX[1] + 1;
         pointY[2] = pointY[1] - 1;
         pointX[3] = pointX[2];
         pointY[3] = pointY[2] - 1;
         pointX[4] = pointX[3] + 1;
         pointY[4] = pointY[3] - 1;
         pointX[5] = pointX[4];
         pointY[5] = pointY[4] - 1;
         pointX[6] = pointX[5] + 1;
         pointY[6] = pointY[5] - 1;
         pointX[7] = pointX[6] + 1;
         pointY[7] = pointY[6] - 1;
         pointX[8] = pointX[7];
         pointY[8] = pointY[7] - 1;
         pointX[9] = pointX[8] + 1;
         pointY[9] = pointY[8] - 1;
         pointX[10] = pointX[9] + 1;
         pointY[10] = pointY[9];
         pointX[11] = pointX[10] + 1;
         pointY[11] = pointY[10] - 1;
         pointX[12] = pointX[11] + 1;
         pointY[12] = pointY[11] - 1;
         pointX[13] = pointX[12] + 1;
         pointY[13] = pointY[12];
         pointX[14] = pointX[13] + 1;
         pointY[14] = pointY[13] - 1;
         pointX[15] = pointX[14] + 1;
         pointY[15] = pointY[14];
         pointX[16] = pointX[15] + 1;
         pointY[16] = pointY[15] - 1;
         pointX[17] = pointX[16] + 4;
         pointY[17] = pointY[16];
         g.drawPolyline(pointX, pointY, 18);
      }

      public void drawRightTopPolyLine40(Graphics g, int width, int y) {
         int[] pointX = new int[18];
         int[] PointY = new int[18];
         pointX[0] = width - 2;
         PointY[0] = y + 17;
         pointX[1] = pointX[0];
         PointY[1] = PointY[0] - 4;
         pointX[2] = pointX[1] - 1;
         PointY[2] = PointY[1] - 1;
         pointX[3] = pointX[2];
         PointY[3] = PointY[2] - 1;
         pointX[4] = pointX[3] - 1;
         PointY[4] = PointY[3] - 1;
         pointX[5] = pointX[4];
         PointY[5] = PointY[4] - 1;
         pointX[6] = pointX[5] - 1;
         PointY[6] = PointY[5] - 1;
         pointX[7] = pointX[6] - 1;
         PointY[7] = PointY[6] - 1;
         pointX[8] = pointX[7];
         PointY[8] = PointY[7] - 1;
         pointX[9] = pointX[8] - 1;
         PointY[9] = PointY[8] - 1;
         pointX[10] = pointX[9] - 1;
         PointY[10] = PointY[9];
         pointX[11] = pointX[10] - 1;
         PointY[11] = PointY[10] - 1;
         pointX[12] = pointX[11] - 1;
         PointY[12] = PointY[11] - 1;
         pointX[13] = pointX[12] - 1;
         PointY[13] = PointY[12];
         pointX[14] = pointX[13] - 1;
         PointY[14] = PointY[13] - 1;
         pointX[15] = pointX[14] - 1;
         PointY[15] = PointY[14];
         pointX[16] = pointX[15] - 1;
         PointY[16] = PointY[15] - 1;
         pointX[17] = pointX[16] - 4;
         PointY[17] = PointY[16];
         g.drawPolyline(pointX, PointY, 18);
      }

      public void drawLeftTopPolyLine(Graphics g, int x, int y) {
         int[] pointX = new int[7];
         int[] pointY = new int[7];
         pointX[0] = x + 1;
         pointY[0] = y + 7;
         pointX[1] = pointX[0];
         pointY[1] = pointY[0] - 2;
         pointX[2] = pointX[1] + 1;
         pointY[2] = pointY[1] - 1;
         pointX[3] = pointX[2] + 1;
         pointY[3] = pointY[2] - 1;
         pointX[4] = pointX[3] + 1;
         pointY[4] = pointY[3] - 1;
         pointX[5] = pointX[4] + 1;
         pointY[5] = pointY[4] - 1;
         pointX[6] = pointX[5] + 2;
         pointY[6] = pointY[5];
         g.drawPolyline(pointX, pointY, 7);
      }

      public void drawRightTopPolyLine(Graphics g, int width, int y) {
         int[] pointX = new int[7];
         int[] pointY = new int[7];
         pointX[0] = width - 2;
         pointY[0] = y + 7;
         pointX[1] = pointX[0];
         pointY[1] = pointY[0] - 2;
         pointX[2] = pointX[1] - 1;
         pointY[2] = pointY[1] - 1;
         pointX[3] = pointX[2] - 1;
         pointY[3] = pointY[2] - 1;
         pointX[4] = pointX[3] - 1;
         pointY[4] = pointY[3] - 1;
         pointX[5] = pointX[4] - 1;
         pointY[5] = pointY[4] - 1;
         pointX[6] = pointX[5] - 2;
         pointY[6] = pointY[5];
         g.drawPolyline(pointX, pointY, 7);
      }
   }

   public static class PopupRoundedBorder implements Border {
      @Override
      public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
         int arcSize = 20;
         if (g instanceof Graphics2D && !JBColor.isBright()) {
            Graphics2D g2d = (Graphics2D)g;
            Shape clip = g2d.getClip();
            Color color1 = PluginColorUtil.POPUP_BORDER;
            Color color2 = c.getBackground();
            g2d.setClip(x, y, width, arcSize / 2);
            g2d.setColor(color1);
            g2d.drawRoundRect(x, y, width - 1, height - 1, arcSize, arcSize);
            g2d.setClip(clip);
            GradientPaint gradientPaint = new GradientPaint(0.0F, arcSize / 2, color1, 2.0F, arcSize / 2 + height / 5, color2);
            g2d.setPaint(gradientPaint);
            g2d.drawLine(x, arcSize / 2, x, arcSize / 2 + height / 5);
            gradientPaint = new GradientPaint(width - 2, arcSize / 2, color1, width - 2, arcSize / 2 + height / 5, color2);
            g2d.setPaint(gradientPaint);
            g2d.drawLine(x + width - 1, arcSize / 2, x + width - 1, arcSize / 2 + height / 5);
         } else {
            g.setColor(PluginColorUtil.POPUP_BORDER);
            g.drawRoundRect(x, y, width - 1, height - 1, arcSize, arcSize);
         }
      }

      @Override
      public Insets getBorderInsets(Component component) {
         return JBUI.insets(1);
      }

      @Override
      public boolean isBorderOpaque() {
         return false;
      }
   }

   private static class PopupRounder implements JBPopupListener {
      private JPanel content;

      public PopupRounder(JPanel content) {
         this.content = content;
      }

      public void beforeShown(@NotNull LightweightWindowEvent event) {
         JBPopup jbPopup = event.asPopup();
         JRootPane rootPane = jbPopup.getContent().getRootPane();
         Container parent = rootPane.getParent();
         if (parent.getClass().toString().equals("class javax.swing.Popup$HeavyWeightWindow")) {
            Rectangle bounds = parent.getBounds();
            if (bounds.width <= 1 || bounds.height <= 1) {
               return;
            }

            this.content.setBorder(new PluginPopupFactory.PopupRoundedBorder());
         }
      }
   }
}
