package com.homework.plugin.terminal;

import com.homework.plugin.service.CourseTerminalState;
import com.homework.plugin.service.lang.TaskTerminal;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.SystemInfoRt;
import java.util.List;
import org.jetbrains.plugins.terminal.LocalTerminalCustomizer;
import org.jetbrains.plugins.terminal.TerminalTabState;
import org.jetbrains.plugins.terminal.TerminalToolWindowManager;

public final class CourseTerminalTabs implements TaskTerminal {
   @Override
   public void openInTaskFolder(Project project, String taskFolder) {
      TerminalTabState state = new TerminalTabState();
      state.myWorkingDirectory = taskFolder;
      state.myShellCommand = ownCommand(project);
      TerminalToolWindowManager manager = TerminalToolWindowManager.getInstance(project);
      manager.createNewSession(manager.getTerminalRunner(), state);
   }

   private static List<String> ownCommand(Project project) {
      return CourseTerminalState.get().fallbackTabCommand(project, customizerRegistered(), SystemInfoRt.isWindows);
   }

   private static boolean customizerRegistered() {
      try {
         return registered(LocalTerminalCustomizer.EP_NAME.getExtensionList());
      } catch (LinkageError gone) {
         return false;
      }
   }

   static boolean registered(List<?> extensions) {
      return extensions.stream().anyMatch(CourseTerminalCustomizer.class::isInstance);
   }
}
