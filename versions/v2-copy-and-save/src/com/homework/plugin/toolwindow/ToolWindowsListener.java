package com.homework.plugin.toolwindow;

import com.homework.plugin.service.UIRepaintService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.openapi.wm.ex.ToolWindowManagerListener;
import org.jetbrains.annotations.NotNull;

public class ToolWindowsListener implements ToolWindowManagerListener {
   private static final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   public static boolean tasksToolWindowReady = false;
   public static boolean conditionToolWindowReady = false;

   public void stateChanged(@NotNull ToolWindowManager toolWindowManager) {
      if (tasksToolWindowReady && conditionToolWindowReady) {
         repaintService.restoreToolWindowsWidth();
      }
   }

   public void toolWindowShown(@NotNull ToolWindow toolWindow) {
      super.toolWindowShown(toolWindow);
   }
}
