package com.homework.plugin.northpanel;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public final class PanelClick {
   private PanelClick() {
   }

   public static boolean isActivating(int button, boolean popupTrigger) {
      return button == 1 && !popupTrigger;
   }

   public static MouseAdapter onAction(final Runnable action) {
      return new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent e) {
            if (PanelClick.isActivating(e.getButton(), e.isPopupTrigger())) {
               action.run();
            }
         }
      };
   }

   public static MouseAdapter onPopup(final Runnable action) {
      return new MouseAdapter() {
         @Override
         public void mousePressed(MouseEvent e) {
            if (PanelClick.isActivating(e.getButton(), e.isPopupTrigger())) {
               action.run();
            }
         }
      };
   }
}
