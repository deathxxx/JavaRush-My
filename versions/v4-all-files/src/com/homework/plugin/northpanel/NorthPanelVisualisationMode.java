package com.homework.plugin.northpanel;

import com.homework.plugin.ui.PluginColorUtil;
import java.awt.Color;

public enum NorthPanelVisualisationMode {
   PREPARATION(PluginColorUtil.NORTH_PANEL_BG_1, PluginColorUtil.NORTH_PANEL_BORDER_1, false),
   TASK_SELECTION(PluginColorUtil.NORTH_PANEL_BG_1, PluginColorUtil.NORTH_PANEL_BORDER_1, true),
   TASK_SOLVING(PluginColorUtil.NORTH_PANEL_BG_2, PluginColorUtil.NORTH_PANEL_BORDER_2, true),
   DEBUG(PluginColorUtil.NORTH_PANEL_BG_2, PluginColorUtil.NORTH_PANEL_BORDER_2, true);

   private final Color eastBackgroundColor;
   private final Color eastBorderColor;
   private final boolean isAuthorized;

   NorthPanelVisualisationMode(Color eastBackgroundColor, Color eastBorderColor, boolean isAuthorized) {
      this.eastBackgroundColor = eastBackgroundColor;
      this.eastBorderColor = eastBorderColor;
      this.isAuthorized = isAuthorized;
   }

   public Color getEastBackgroundColor() {
      return this.eastBackgroundColor;
   }

   public Color getEastBorderColor() {
      return this.eastBorderColor;
   }

   public boolean isAuthorized() {
      return this.isAuthorized;
   }
}
