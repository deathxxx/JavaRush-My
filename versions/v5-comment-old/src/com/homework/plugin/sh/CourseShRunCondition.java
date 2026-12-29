package com.homework.plugin.sh;

import com.homework.plugin.service.CourseTerminalState;
import com.homework.plugin.task.ShellTerminal;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.SystemInfoRt;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.sh.run.ShRunnerAdditionalCondition;
import org.jetbrains.annotations.NotNull;

public final class CourseShRunCondition implements ShRunnerAdditionalCondition {
   public boolean isRunningProhibitedForElement(@NotNull PsiElement element) {
      return SystemInfoRt.isWindows && prohibited(CourseTerminalState.get(), element.getProject());
   }

   public boolean isRunningProhibitedForFile(@NotNull PsiFile file) {
      return SystemInfoRt.isWindows && prohibited(CourseTerminalState.get(), file.getProject());
   }

   static boolean prohibited(CourseTerminalState state, Project project) {
      CourseTerminalState.Tab tab = state.tab(project);
      return ShellTerminal.hidesShellScriptRun(true, tab.ours(), tab.standard());
   }
}
