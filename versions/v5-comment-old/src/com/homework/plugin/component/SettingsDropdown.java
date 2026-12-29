package com.homework.plugin.component;

import com.homework.plugin.northpanel.PluginMouseAdapter;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.user.settings.UserSettingsVariant;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;

public class SettingsDropdown extends JComboBox<UserSettingsVariant> {
   private UserSettingsVariant[] items;
   private boolean isActive;
   private static final Image dropdownImgBg = PluginImageUtil.getSettingsDropdownBg();
   private static final Image dropdownArrow = PluginImageUtil.getSettingsDropdownArrow();
   private static final Color activeBg = PluginColorUtil.INPUT_FIELD_BG;
   private static final Color selectedBg = PluginColorUtil.POPUP_HOVER_BG;

   public SettingsDropdown(UserSettingsVariant[] items, boolean isActive, UserSettingsVariant selected) {
      super(items);
      this.items = items;
      this.isActive = isActive;
      this.setPreferredSize(new Dimension(220, 44));
      this.setLayout(new FlowLayout(0, 0, 0));
      this.setBorder(Borders.empty());
      this.setEnabled(isActive);
      this.setUI(new SettingsDropdown.MyDropdownUi());
      this.setRenderer(new SettingsDropdown.SettingsDropdownRenderer());
      this.setFont(Fonts.label().deriveFont(13.0F));
      this.setForeground(PluginColorUtil.POPUP_FONT);
      this.addMouseListener(new PluginMouseAdapter());
      this.setSelectedItem(selected);
   }

   @Override
   public void paint(Graphics g) {
      super.paint(g);
   }

   private static class DropdownItem extends JLabel {
      private UserSettingsVariant variant;

      public DropdownItem(UserSettingsVariant variant) {
         super(variant.getDisplayedName());
         this.variant = variant;
         this.setBorder(Borders.empty(0, 16));
         this.setPreferredSize(new Dimension(220, 44));
         this.setFont(Fonts.label().deriveFont(13.0F));
         this.setForeground(PluginColorUtil.POPUP_FONT);
      }

      @Override
      public void paint(Graphics g) {
         super.paint(g);
      }
   }

   private class MyDropdownUi extends BasicComboBoxUI {
      @Override
      protected void installDefaults() {
      }

      @Override
      public void setPopupVisible(JComboBox<?> c, boolean v) {
         if (SettingsDropdown.this.isActive) {
            super.setPopupVisible(c, v);
         }
      }

      @Override
      protected void installComponents() {
         this.comboBox.add(this.currentValuePane);
      }

      @Override
      public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
         g.setColor(PluginColorUtil.POPUP_BG);
         g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
         if (!SettingsDropdown.this.isActive) {
            Graphics2D g2 = (Graphics2D)g;
            float alpha = 0.5F;
            AlphaComposite alcom = AlphaComposite.getInstance(3, alpha);
            g2.setComposite(alcom);
         }

         g.drawImage(SettingsDropdown.dropdownImgBg, 0, 0, null);
         int x = bounds.width - SettingsDropdown.dropdownArrow.getWidth(null) - 15;
         int y = bounds.height / 2 - SettingsDropdown.dropdownArrow.getHeight(null) / 2;
         g.drawImage(SettingsDropdown.dropdownArrow, x, y, null);
         super.paintCurrentValue(g, bounds, hasFocus);
      }

      @Override
      protected Rectangle rectangleForCurrentValue() {
         return new Rectangle(220, 44);
      }
   }

   private static class SettingsDropdownRenderer implements ListCellRenderer<UserSettingsVariant> {
      public Component getListCellRendererComponent(
         JList<? extends UserSettingsVariant> jList, UserSettingsVariant userSettingsVariant, int index, boolean isSelected, boolean cellHasFocus
      ) {
         SettingsDropdown.DropdownItem dropdownItem = new SettingsDropdown.DropdownItem(userSettingsVariant);
         if (isSelected) {
            dropdownItem.setBackground(SettingsDropdown.selectedBg);
         } else {
            dropdownItem.setBackground(SettingsDropdown.activeBg);
         }

         if (index != -1) {
            dropdownItem.setOpaque(true);
         }

         return dropdownItem;
      }
   }
}
