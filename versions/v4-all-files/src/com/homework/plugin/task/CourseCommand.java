package com.homework.plugin.task;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record CourseCommand(
   String title,
   String workDir,
   List<List<String>> steps,
   Map<String, String> env,
   Charset charset,
   boolean interactive,
   List<String> header,
   int quietSteps,
   String quietFailed
) {
   public CourseCommand(
      String title, String workDir, List<List<String>> steps, Map<String, String> env, Charset charset, boolean interactive, List<String> header
   ) {
      this(title, workDir, steps, env, charset, interactive, header, 0, null);
   }

   public CourseCommand(
      String title,
      String workDir,
      List<List<String>> steps,
      Map<String, String> env,
      Charset charset,
      boolean interactive,
      List<String> header,
      int quietSteps,
      String quietFailed
   ) {
      if (title != null && !title.isBlank()) {
         Objects.requireNonNull(workDir, "workDir");
         steps = List.copyOf(steps.stream().map(List::copyOf).toList());
         if (!steps.isEmpty() && !steps.stream().anyMatch(step -> step.isEmpty() || step.get(0).isBlank())) {
            env = Map.copyOf(env);
            header = List.copyOf(header);
            if (quietSteps >= 0 && quietSteps < steps.size()) {
               this.title = title;
               this.workDir = workDir;
               this.steps = steps;
               this.env = env;
               this.charset = charset;
               this.interactive = interactive;
               this.header = header;
               this.quietSteps = quietSteps;
               this.quietFailed = quietFailed;
            } else {
               throw new IllegalArgumentException("тихих шагов " + quietSteps + " из " + steps.size() + ": видимый шаг нужен");
            }
         } else {
            throw new IllegalArgumentException("у каждого шага команды есть программа: " + steps);
         }
      } else {
         throw new IllegalArgumentException("у команды курса нет имени вкладки");
      }
   }

   public List<String> shownStep() {
      return this.steps.get(this.quietSteps);
   }

   public static CourseCommand of(String title, String workDir, List<String> step) {
      return new CourseCommand(title, workDir, List.of(step), Map.of(), null, false, List.of());
   }

   public CourseCommand withFirstHeaderLine(String line) {
      List<String> lines = new ArrayList<>();
      lines.add(line);
      lines.addAll(this.header);
      return new CourseCommand(this.title, this.workDir, this.steps, this.env, this.charset, this.interactive, lines, this.quietSteps, this.quietFailed);
   }

   public CourseCommand withOutput(Charset charset, Map<String, String> env) {
      return new CourseCommand(this.title, this.workDir, this.steps, env, charset, this.interactive, this.header, this.quietSteps, this.quietFailed);
   }

   public List<String> headerFor(boolean started, String failedProgram, List<String> missing) {
      if (!missing.isEmpty()) {
         return List.of();
      }

      boolean fromTaskModules = failedProgram != null && ToolLookup.ONLY_FROM_TASK_MODULES.contains(CourseCommands.programName(failedProgram));
      return !started && !fromTaskModules ? List.of() : this.header;
   }
}
