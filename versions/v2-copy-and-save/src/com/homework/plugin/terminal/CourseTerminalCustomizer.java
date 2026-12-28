package com.homework.plugin.terminal;

import com.homework.plugin.mentor.MentorTerminalLabel;
import com.homework.plugin.service.CourseTerminalState;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.task.ShellTerminal;
import com.homework.plugin.task.ToolLookup;
import com.homework.plugin.task.ToolPath;
import com.homework.plugin.util.Failures;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.application.PluginPathManager;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.SystemInfoRt;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.plugins.terminal.LocalTerminalCustomizer;
import org.jetbrains.plugins.terminal.TerminalProjectOptionsProvider;

public final class CourseTerminalCustomizer extends LocalTerminalCustomizer {
   public String[] customizeCommandAndEnvironment(
      @NotNull Project project, @Nullable String workingDirectory, @NotNull String[] command, @NotNull Map<String, String> envs
   ) {
      label(
         CourseTerminalState.get(),
         project,
         envs,
         MentorTerminalLabel.idePid(),
         MentorTerminalLabel::newTab,
         System.getProperty("javarush.plugin.mentor-files")
      );
      return !SystemInfoRt.isWindows
         ? customizePosix(
            CourseTerminalState.get(),
            project,
            workingDirectory,
            command,
            envs,
            SystemInfoRt.isMac ? ToolLookup.Os.MAC : ToolLookup.Os.LINUX,
            CourseTerminalCustomizer::layerFile,
            () -> startDirectory(project)
         )
         : customize(
            CourseTerminalState.get(), project, workingDirectory, command, envs, CourseTerminalCustomizer::integrationScript, CourseTerminalCustomizer::rcFile
         );
   }

   @Nullable
   protected String getDefaultFolder(@NotNull Project project) {
      return defaultFolder(CourseTerminalState.get(), project, SystemInfoRt.isWindows);
   }

   static String[] customize(
      CourseTerminalState state,
      Project project,
      String workingDirectory,
      String[] command,
      Map<String, String> envs,
      Supplier<String> integrationScript,
      Supplier<String> rcWrapper
   ) {
      try {
         CourseTerminalState.Tab tab = state.tab(project);
         String[] bash = new String[1];
         ShellTerminal.Choice choice = ShellTerminal.decide(true, tab.ours(), tab.standard(), Arrays.asList(command), envs, () -> bash[0] = state.gitBash());
         state.noticeFor(choice, project);
         state.tabDecided(choice);
         if (choice != ShellTerminal.Choice.REPLACE && choice != ShellTerminal.Choice.INTEGRATE) {
            if (tab.standard()) {
               state.log().log(Level.INFO, "Terminal tab of the course project keeps its command: " + choice);
            }

            return command;
         } else {
            String script = integrationScript.get();
            String wrapper = rcWrapper.get();
            String rc = ShellTerminal.rcFile(wrapper, script);
            List<String> result = choice == ShellTerminal.Choice.REPLACE
               ? ShellTerminal.command(bash[0], rc)
               : ShellTerminal.integrated(Arrays.asList(command), rc);
            String taskFolder = state.currentTaskFolder();
            String enter = wrapper == null
               ? null
               : ShellTerminal.folderToEnter(
                  ToolLookup.Os.WINDOWS, ShellTerminal.Shell.BASH, workingDirectory, state.projectRoot(project), taskFolder, state.isFolder(taskFolder), null
               );
            ShellTerminal.adjustEnvironment(envs, ShellTerminal.ceilingFor(enter != null ? enter : workingDirectory, taskFolder), tab.kind());
            ShellTerminal.rcEnvironment(envs, wrapper, script, enter);
            String added = addCourseTools(state, choice, envs);
            state.log()
               .log(
                  Level.INFO,
                  "Terminal tab of the course project ("
                     + choice
                     + "): "
                     + result
                     + " instead of "
                     + command[0]
                     + (enter != null ? ", moves to " + enter : "")
                     + (added != null ? ", PATH + " + added : "")
               );
            return result.toArray(new String[0]);
         }
      } catch (RuntimeException failure) {
         Failures.logUnlessCancelled(state.log(), "Cannot apply the course terminal standard", failure);
         return command;
      }
   }

   static String[] customizePosix(
      CourseTerminalState state,
      Project project,
      String workingDirectory,
      String[] command,
      Map<String, String> envs,
      ToolLookup.Os os,
      Function<ShellTerminal.Shell, String> layerFile,
      Supplier<ShellTerminal.StartDirectory> startDirectory
   ) {
      try {
         ShellTerminal.PosixTab shell = ShellTerminal.posixTab(Arrays.asList(command));
         if (shell != null && state.tab(project).standard()) {
            String taskFolder = state.currentTaskFolder();
            String enter = ShellTerminal.folderToEnter(
               os,
               shell.shell(),
               workingDirectory,
               state.projectRoot(project),
               taskFolder,
               state.isFolder(taskFolder),
               () -> ShellTerminal.plusFolder(startDirectory.get(), state::isFolder)
            );
            if (enter == null) {
               return command;
            } else {
               String layer = layerFile.apply(shell.shell());
               List<String> result = layer == null ? null : ShellTerminal.posixLayer(shell, Arrays.asList(command), envs, layer, enter);
               if (result == null) {
                  state.log().log(Level.INFO, "Terminal tab of the course project stays in " + workingDirectory + ": no " + shell.shell() + " layer");
                  return command;
               } else {
                  state.log().log(Level.INFO, "Terminal tab of the course project (" + shell.shell() + ") moves to " + enter);
                  return result.toArray(new String[0]);
               }
            }
         } else {
            return command;
         }
      } catch (RuntimeException failure) {
         Failures.logUnlessCancelled(state.log(), "Cannot move the terminal tab of the course project to the task folder", failure);
         return command;
      }
   }

   static void label(CourseTerminalState state, Project project, Map<String, String> envs, long pid, Supplier<String> tab, String mentorFiles) {
      try {
         if (MentorTerminalLabel.enabled(mentorFiles) && state.tab(project).ours()) {
            MentorTerminalLabel.put(envs, pid, tab.get());
         }
      } catch (RuntimeException failure) {
         Failures.logUnlessCancelled(state.log(), "Cannot label the terminal tab of the course project", failure);
      }
   }

   static String addCourseTools(CourseTerminalState state, ShellTerminal.Choice choice, Map<String, String> envs) {
      if (!ShellTerminal.appendsCourseTools(choice)) {
         return null;
      }

      try {
         ToolPath.Appended path = ToolPath.append(envs, state.courseToolFolders(envs), ToolLookup.Os.WINDOWS);
         if (path == null) {
            return null;
         }

         envs.put(path.variable().name(), path.variable().value());
         return path.added().toString();
      } catch (RuntimeException failure) {
         Failures.logUnlessCancelled(state.log(), "Cannot add the course programs to PATH of the terminal tab", failure);
         return null;
      }
   }

   static String defaultFolder(CourseTerminalState state, Project project, boolean windows) {
      if (windows) {
         return null;
      }

      try {
         CourseTerminalState.Tab tab = state.tab(project);
         String folder = tab.standard() ? state.currentTaskFolder() : null;
         return ShellTerminal.defaultFolder(tab.ours(), tab.standard(), folder, state.isFolder(folder));
      } catch (RuntimeException failure) {
         Failures.logUnlessCancelled(state.log(), "Cannot choose the terminal folder of the course project", failure);
         return null;
      }
   }

   private static String integrationScript() {
      File script = PluginPathManager.getPluginResource(LocalTerminalCustomizer.class, "shell-integrations/bash/bash-integration.bash");
      return script != null && script.isFile() ? script.getAbsolutePath() : null;
   }

   private static String rcFile() {
      String pluginId = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("plugin.id");
      return CourseBashRc.path(PathManager.getSystemPath(), pluginId, CourseTerminalState.get().log());
   }

   private static String layerFile(ShellTerminal.Shell shell) {
      String pluginId = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("plugin.id");
      Logger log = CourseTerminalState.get().log();
      return shell == ShellTerminal.Shell.ZSH
         ? CourseZshRc.path(PathManager.getSystemPath(), pluginId, log)
         : CourseBashRc.posixPath(PathManager.getSystemPath(), pluginId, log);
   }

   private static ShellTerminal.StartDirectory startDirectory(Project project) {
      try {
         TerminalProjectOptionsProvider options = TerminalProjectOptionsProvider.getInstance(project);
         return new ShellTerminal.StartDirectory(options.getState().getStartingDirectory(), options.getDefaultStartingDirectory());
      } catch (ProcessCanceledException cancelled) {
         throw cancelled;
      } catch (RuntimeException | LinkageError unknown) {
         CourseTerminalState.get().log().log(Level.INFO, "Terminal start directory is unknown, the tab stays where the IDE opens it: " + unknown);
         return null;
      }
   }
}
