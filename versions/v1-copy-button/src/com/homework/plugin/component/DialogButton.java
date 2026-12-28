package com.homework.plugin.component;

import com.homework.plugin.northpanel.PluginMouseAdapter;
import com.homework.plugin.ui.PluginColorUtil;
import com.intellij.ui.RoundedLineBorder;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JButton;

public class DialogButton extends JButton {
   private boolean isFilled;
   private int height = 44;
   private int width = 243;
   private int arcSize = 16;
   private int borderThickness = 1;
   private Color color;
   private Color fontColor = null;

   public DialogButton(Color color, String text, boolean isFilled, int width, int height, int arcSize) {
      this.color = color;
      this.isFilled = isFilled;
      this.width = width;
      this.height = height;
      this.arcSize = arcSize;
      this.addMouseListener(new PluginMouseAdapter());
      this.setText(text);
      this.setBorder(new RoundedLineBorder(color == null ? PluginColorUtil.DIALOG_BUTTON : color, this.arcSize, this.borderThickness));
      this.setFont(Fonts.label().deriveFont(1, 14.0F));
      this.setContentAreaFilled(false);
      int textWidth = this.getFontMetrics(this.getFont()).stringWidth(this.getText());
      this.setPreferredSize(new Dimension(Math.max(textWidth + this.arcSize, this.width), this.height));
      this.setMinimumSize(new Dimension(Math.max(textWidth + this.arcSize, this.width), this.height));
      this.revalidate();
      this.repaint();
   }

   public DialogButton(String text, boolean isFilled, int width, int height, int arcSize) {
      this(null, text, isFilled, width, height, arcSize);
   }

   public DialogButton(String text, boolean isFilled, int width, int height, int arcSize, Color fontColor) {
      this(null, text, isFilled, width, height, arcSize);
      this.fontColor = fontColor;
   }

   public void onClick(Runnable action) {
      if (action != null) {
         this.addActionListener(event -> action.run());
      }
   }

   @Override
   protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D)g;
      Color bg;
      Color text;
      if (this.isFilled) {
         if (this.color != null) {
            bg = this.color;
            text = PluginColorUtil.DIALOG_BUTTON_DEFAULT;
         } else {
            bg = PluginColorUtil.DIALOG_BUTTON;
            text = this.fontColor == null ? PluginColorUtil.DIALOG_BUTTON_FILLED_FONT : this.fontColor;
         }

         g2.setColor(bg);
         g2.fillRoundRect(0, 0, this.getWidth() - this.borderThickness, this.height - this.borderThickness, this.arcSize, this.arcSize);
      } else if (this.color != null) {
         bg = PluginColorUtil.DIALOG_BUTTON_DEFAULT;
         text = this.color;
      } else {
         bg = PluginColorUtil.DIALOG_BUTTON_BG;
         text = this.fontColor == null ? PluginColorUtil.DIALOG_BUTTON : this.fontColor;
      }

      this.setBackground(bg);
      this.setForeground(text);
      super.paintComponent(g);
   }
}
