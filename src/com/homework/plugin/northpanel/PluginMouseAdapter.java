package com.homework.plugin.northpanel;

import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class PluginMouseAdapter extends MouseAdapter {
   @Override
   public void mouseEntered(MouseEvent e) {
      e.getComponent().setCursor(new Cursor(12));
   }

   @Override
   public void mouseExited(MouseEvent e) {
      e.getComponent().setCursor(new Cursor(0));
   }
}
