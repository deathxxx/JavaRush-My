package com.homework.plugin.popup;

import com.intellij.openapi.ui.VerticalFlowLayout;
import com.intellij.util.ResourceUtil;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.Toolkit;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class LoadingPanel extends JPanel {
   public LoadingPanel() {
      this.setPreferredSize(new Dimension(550, 400));
      this.setLayout(new VerticalFlowLayout(1));
      JLabel loadingGif = new JLabel();
      Image image = Toolkit.getDefaultToolkit().createImage(ResourceUtil.getResource(this.getClass().getClassLoader(), "/icons", "loading.gif"));
      loadingGif.setIcon(new ImageIcon(image));
      loadingGif.setHorizontalAlignment(0);
      this.add(loadingGif);
   }
}
