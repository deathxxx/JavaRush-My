package com.homework.plugin.popup;

import java.awt.Graphics;
import javax.swing.JPanel;

public class PopupContent extends JPanel {
   @Override
   public void paint(Graphics g) {
      super.paint(g);
      this.paintBorder(g);
   }
}
