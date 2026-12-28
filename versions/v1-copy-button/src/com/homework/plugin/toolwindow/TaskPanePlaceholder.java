package com.homework.plugin.toolwindow;

import com.homework.plugin.ui.HtmlSafeText;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

public final class TaskPanePlaceholder {
   private TaskPanePlaceholder() {
   }

   public static String messageKey(TaskPanePlaceholder.State state) {
      return switch (state) {
         case LOADING -> "tasks.loading";
         case FAILED -> "tasks.failed";
         case NOT_LOGGED_IN -> "tasks.login.required";
      };
   }

   public static JComponent of(String message) {
      JPanel box = new JPanel(new GridBagLayout());
      box.setOpaque(false);
      JLabel label = new JLabel("<html><div style='text-align:center;'>" + HtmlSafeText.escape(message) + "</div></html>", 0);
      label.setEnabled(false);
      box.add(label);
      JPanel outer = new JPanel(new BorderLayout());
      outer.setOpaque(false);
      outer.add(box, "Center");
      return outer;
   }

   public enum State {
      LOADING,
      FAILED,
      NOT_LOGGED_IN;
   }
}
