package com.homework.plugin.popup;

import com.homework.plugin.northpanel.PanelClick;
import com.homework.plugin.ui.PluginColorUtil;
import com.intellij.util.ui.JBUI.Borders;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

public class HoverableMenuItem extends JPanel {
   private Color defaultColor;
   private Color hoverColor;
   private List<MouseListener> mouseListenerList = new ArrayList<>();

   public HoverableMenuItem(MouseListener... mouseListeners) {
      this(PluginColorUtil.POPUP_BG, PluginColorUtil.POPUP_HOVER_BG, mouseListeners);
   }

   public HoverableMenuItem(Color defaultColor, Color hoverColor, MouseListener... mouseListeners) {
      this.defaultColor = defaultColor;
      this.hoverColor = hoverColor;
      this.setLayout(new FlowLayout(0, 0, 0));
      this.setBorder(Borders.empty());
      this.setBackground(this.defaultColor);

      for (MouseListener mouseListener : mouseListeners) {
         this.addMouseListener(leftButtonOnly(mouseListener));
      }

      this.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseEntered(MouseEvent e) {
            HoverableMenuItem.this.setBackground(HoverableMenuItem.this.hoverColor);
            HoverableMenuItem.this.repaint();
         }

         @Override
         public void mouseExited(MouseEvent e) {
            HoverableMenuItem.this.setBackground(HoverableMenuItem.this.defaultColor);
            HoverableMenuItem.this.repaint();
         }
      });
   }

   private static MouseListener leftButtonOnly(final MouseListener delegate) {
      return new MouseListener() {
         @Override
         public void mouseClicked(MouseEvent e) {
            if (this.isLeft(e)) {
               delegate.mouseClicked(e);
            }
         }

         @Override
         public void mousePressed(MouseEvent e) {
            if (this.isLeft(e)) {
               delegate.mousePressed(e);
            }
         }

         @Override
         public void mouseReleased(MouseEvent e) {
            if (this.isLeft(e)) {
               delegate.mouseReleased(e);
            }
         }

         @Override
         public void mouseEntered(MouseEvent e) {
            delegate.mouseEntered(e);
         }

         @Override
         public void mouseExited(MouseEvent e) {
            delegate.mouseExited(e);
         }

         private boolean isLeft(MouseEvent e) {
            return PanelClick.isActivating(e.getButton(), e.isPopupTrigger());
         }
      };
   }
}
