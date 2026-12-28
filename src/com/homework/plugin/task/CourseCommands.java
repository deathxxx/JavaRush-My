package com.homework.plugin.task;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public final class CourseCommands {
   private static final List<String> NODE = List.of("node", "npm", "npx", "tsc");
   private static final List<String> PACKAGE_TOOLS = List.of("npm", "npx", "tsc");
   private static final List<String> PYTHON = List.of("python", "python3", "py", "pip", "pip3");

   private CourseCommands() {
   }

   public static CourseCommand forRun(TaskProfile.Run run, String title, Path taskFolder, String projectRoot) {
      return forRun(run, title, taskFolder, projectRoot, null, null);
   }

   public static CourseCommand forRun(TaskProfile.Run run, String title, Path taskFolder, String projectRoot, Collection<String> rootNames, String packagesHint) {
      return forRun(run, title, taskFolder, projectRoot, rootNames, packagesHint, null);
   }

   public static CourseCommand forRun(
      TaskProfile.Run run, String title, Path taskFolder, String projectRoot, Collection<String> rootNames, String packagesHint, String serveMode
   ) {
      return forRun(run, title, taskFolder, projectRoot, rootNames, packagesHint, serveMode, null);
   }

   public static CourseCommand forRun(
      TaskProfile.Run run,
      String title,
      Path taskFolder,
      String projectRoot,
      Collection<String> rootNames,
      String packagesHint,
      String serveMode,
      String vendorHint
   ) {
      if (run.kind() != TaskProfile.RunKind.COURSE_COMMAND) {
         return null;
      }

      List<List<String>> steps = new ArrayList<>();

      for (String before : run.before()) {
         steps.add(split(before));
      }

      List<String> command = split(run.command());
      PhpServe.Mode phpMode = null;
      if (PhpServe.isServe(command)) {
         phpMode = PhpServe.mode(rootNames, serveMode);
         command = PhpServe.step(phpMode, serveMode);
      }

      steps.add(command);
      String workDir = run.workDir() == TaskProfile.WorkDir.PROJECT && projectRoot != null ? projectRoot : taskFolder.toString();
      String tool = command.get(0);
      Map<String, String> env = new TreeMap<>(envFor(tool));
      env.putAll(noSilentInstall(tool));
      List<String> header = packagesHint != null && packagesMissing(steps, rootNames)
         ? List.of(packagesHint)
         : (vendorHint != null && PhpServe.vendorMissing(phpMode, rootNames) ? List.of(vendorHint) : List.of());
      return new CourseCommand(title, workDir, steps, env, charsetFor(tool), false, header);
   }

   public static boolean packagesMissing(List<List<String>> steps, Collection<String> rootNames) {
      if (rootNames != null && rootNames.contains("package.json") && !rootNames.contains("node_modules")) {
         for (List<String> step : steps) {
            if (PACKAGE_TOOLS.contains(programName(step.get(0)))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static Map<String, String> noSilentInstall(String tool) {
      return "npx".equals(programName(tool)) ? Map.of("npm_config_yes", "false") : Map.of();
   }

   public static CourseCommand npmRunDev(String taskFolder, String taskTitle, ToolLookup.Os os) {
      return utf8(CourseCommand.of("Run Dev : " + taskTitle, ToolLookup.join(os, taskFolder, "myproject"), List.of("npm", "run", "dev")));
   }

   public static CourseCommand npmInstall(String folder) {
      return utf8(CourseCommand.of("npm install", folder, List.of("npm", "install")));
   }

   public static CourseCommand pipInstall(String folder, String requirements, String python) {
      return CourseCommand.of("Pip install", folder, List.of(python, "-m", "pip", "install", "-r", requirements)).withOutput(charsetFor("pip"), envFor("pip"));
   }

   private static CourseCommand utf8(CourseCommand command) {
      String tool = command.steps().get(0).get(0);
      return command.withOutput(charsetFor(tool), envFor(tool));
   }

   public static Charset charsetFor(String tool) {
      String name = programName(tool);
      return !NODE.contains(name) && !PYTHON.contains(name) && !"psql".equals(name) && !"bash".equals(name) ? null : StandardCharsets.UTF_8;
   }

   public static boolean mergesErrors(String tool) {
      return programName(tool).matches("psql(-?\\d+)?");
   }

   public static Map<String, String> envFor(String tool) {
      String name = programName(tool);
      if (PYTHON.contains(name)) {
         return Map.of("PYTHONIOENCODING", "utf-8");
      } else {
         return "psql".equals(name) ? Map.of("PGCLIENTENCODING", "UTF8") : Map.of();
      }
   }

   static String programName(String tool) {
      String name = tool.substring(Math.max(tool.lastIndexOf(47), tool.lastIndexOf(92)) + 1).toLowerCase(Locale.ROOT);

      for (String suffix : List.of(".exe", ".cmd", ".bat")) {
         if (name.endsWith(suffix)) {
            name = name.substring(0, name.length() - suffix.length());
         }
      }

      return name.matches("python3\\.\\d+") ? "python3" : name;
   }

   static List<String> split(String command) {
      List<String> words = new ArrayList<>();
      StringBuilder word = new StringBuilder();
      boolean quoted = false;
      boolean any = false;

      for (char c : command.toCharArray()) {
         if (c == '"') {
            quoted = !quoted;
            any = true;
         } else if (!Character.isWhitespace(c) || quoted) {
            word.append(c);
            any = true;
         } else if (any) {
            words.add(word.toString());
            word.setLength(0);
            any = false;
         }
      }

      if (any) {
         words.add(word.toString());
      }

      if (words.isEmpty()) {
         throw new IllegalArgumentException("пустая команда курса");
      } else {
         return words;
      }
   }
}
