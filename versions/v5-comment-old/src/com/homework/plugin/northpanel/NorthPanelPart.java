package com.homework.plugin.northpanel;

import java.awt.Component;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JPanel;

public abstract class NorthPanelPart extends JPanel {
   protected Map<NorthPanelVisualisationMode, Component> visualizationMap = new HashMap<>();

   public void switchVisualisationMode(NorthPanelVisualisationMode visualisationMode) {
      for (NorthPanelVisualisationMode northPanelVisualisationMode : this.visualizationMap.keySet()) {
         this.visualizationMap.get(northPanelVisualisationMode).setVisible(visualisationMode == northPanelVisualisationMode);
      }
   }
}
