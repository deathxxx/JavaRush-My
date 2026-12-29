package com.homework.plugin.component;

import com.homework.plugin.northpanel.PluginMouseAdapter;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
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

public class ToggleTrueFalseButton extends JPanel {
   private boolean value;
   private boolean isActive = true;
   private static Image trueBg = PluginImageUtil.getSettingsToggleTrueBg();
   private static Image falseBg = PluginImageUtil.getSettingsToggleFalseBg();
   private static Image buttonIcon = PluginImageUtil.getSettingsToggleButton();
   private final ToggleTrueFalseButton.TrueFalseButton trueButton;
   private final ToggleTrueFalseButton.TrueFalseButton falseButton;

   public ToggleTrueFalseButton(boolean value, boolean isActive) {
      this.value = value;
      this.isActive = isActive;
      this.setLayout(new BorderLayout(0, 0));
      this.setBorder(Borders.empty(2));
      this.setBackground(PluginColorUtil.POPUP_BG);
      this.setPreferredSize(new Dimension(51, 26));
      ButtonGroup trueFalseButtonGroup = new ButtonGroup();
      this.trueButton = new ToggleTrueFalseButton.TrueFalseButton(isActive);
      this.trueButton.setEnabled(isActive);
      this.trueButton.addActionListener(actionEvent -> this.toggle());
      this.falseButton = new ToggleTrueFalseButton.TrueFalseButton(isActive);
      this.falseButton.addActionListener(actionEvent -> this.toggle());
      this.falseButton.setEnabled(isActive);
      if (value) {
         this.trueButton.setSelected(true);
      } else {
         this.falseButton.setSelected(true);
      }

      trueFalseButtonGroup.add(this.trueButton);
      trueFalseButtonGroup.add(this.falseButton);
      this.add(this.trueButton, "East");
      this.add(this.falseButton, "West");
   }

   private void toggle() {
      this.setValue(!this.getValue());
      this.trueButton.setSelected(this.getValue());
      this.falseButton.setSelected(!this.getValue());
   }

   public boolean getValue() {
      return this.value;
   }

   public void setValue(boolean value) {
      this.value = value;
      this.repaint();
   }

   @Override
   public void paint(Graphics g) {
      super.paint(g);
      if (!this.isActive) {
         Graphics2D g2 = (Graphics2D)g;
         float alpha = 0.5F;
         AlphaComposite alcom = AlphaComposite.getInstance(3, alpha);
         g2.setComposite(alcom);
      }

      if (this.value && this.isActive) {
         g.drawImage(trueBg, 0, 0, null);
      } else {
         g.drawImage(falseBg, 0, 0, null);
      }

      super.paintChildren(g);
   }

   private static class TrueFalseButton extends JToggleButton {
      private boolean isActive;

      public TrueFalseButton(boolean isActive) {
         this.isActive = isActive;
         this.setContentAreaFilled(false);
         this.setFocusPainted(false);
         this.setBorderPainted(false);
         this.setPreferredSize(new Dimension(21, 21));
         this.setBorder(Borders.empty());
         this.setOpaque(false);
         this.setIcon(IconUtil.createImageIcon(ToggleTrueFalseButton.buttonIcon));
         this.addMouseListener(new PluginMouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
               super.mouseEntered(e);
            }
         });
      }

      @Override
      public void paint(Graphics g) {
         if (!this.isActive) {
            Graphics2D g2 = (Graphics2D)g;
            float alpha = 0.5F;
            AlphaComposite alcom = AlphaComposite.getInstance(3, alpha);
            g2.setComposite(alcom);
         }

         if (this.isSelected()) {
            g.drawImage(ToggleTrueFalseButton.buttonIcon, 0, 0, null);
         }
      }
   }
}
