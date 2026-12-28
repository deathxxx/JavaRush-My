package com.homework.plugin.mentor;

import com.intellij.execution.ExecutionListener;
import com.intellij.execution.process.ProcessHandler;
import com.intellij.execution.runners.ExecutionEnvironment;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

public final class MentorRunListener implements ExecutionListener {
   private final Project project;

   public MentorRunListener(Project project) {
      this.project = project;
   }

   public void processStarting(@NotNull String executorId, @NotNull ExecutionEnvironment env, @NotNull ProcessHandler handler) {
      MentorRunWatch.attach(this.project, handler, executorId, env.getContentToReuse());
   }

   public void processStarted(@NotNull String executorId, @NotNull ExecutionEnvironment env, @NotNull ProcessHandler handler) {
      MentorRunWatch.attach(this.project, handler, executorId, env.getContentToReuse());
   }

   public void processNotStarted(@NotNull String executorId, @NotNull ExecutionEnvironment env, Throwable cause) {
      MentorRunWatch.notStarted(this.project, executorId, cause);
   }

   public void processNotStarted(@NotNull String executorId, @NotNull ExecutionEnvironment env) {
      MentorRunWatch.notStarted(this.project, executorId, null);
   }
}
