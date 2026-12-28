package com.homework.plugin.toolwindow;

import com.homework.plugin.service.PluginToolWindowManager;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ex.ToolWindowManagerListener;
import org.jetbrains.annotations.NotNull;

public final class ConditionShownListener implements ToolWindowManagerListener {
   static final String CONDITION = "Condition";

   public void toolWindowShown(@NotNull ToolWindow toolWindow) {
      if ("Condition".equals(toolWindow.getId())) {
         PluginToolWindowManager.conditionShown(toolWindow);
      }
   }
}
