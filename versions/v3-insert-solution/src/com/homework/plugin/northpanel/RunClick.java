package com.homework.plugin.northpanel;

import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.service.CourseCommandRunner;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.SqlRunFlow;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.homework.plugin.service.shared.SharedFiles;
import com.homework.plugin.task.CourseCommand;
import com.homework.plugin.task.CourseCommands;
import com.homework.plugin.task.CourseTools;
import com.homework.plugin.task.NodeScripts;
import com.homework.plugin.task.PhpServe;
import com.homework.plugin.task.RunFork;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskProfile;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.task.ToolVersions;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.WriteIntent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.project.Project;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class RunClick {
   private RunClick() {
   }

   public static void run(Task task, TaskRunDebugService module) {
      run(task, module, "ide");
   }

   public static void run(Task task, TaskRunDebugService module, String startedBy) {
      click(task, module, false, startedBy);
   }

   static void debug(Task task, TaskRunDebugService module) {
      click(task, module, true, "ide");
   }

   private static void click(Task task, TaskRunDebugService module, boolean debug, String startedBy) {
      if (task == null) {
         LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         PluginNotifications.warn(texts.getString("window.error.title"), texts.getString("task.not.selected"));
      } else {
         TaskProfile row = TaskProfileRows.forKey(task.getNormalizedKey());
         if (!RunFork.asksFolder(row)) {
            toModule(task, module, debug, startedBy);
         } else {
            WriteIntent.run(() -> ApplicationManager.getApplication().runWriteAction(() -> FileDocumentManager.getInstance().saveAllDocuments()));
            Path folder = TaskRootNames.folderOf(task);
            ApplicationManager.getApplication()
               .executeOnPooledThread(
                  () -> {
                     RunFork.Choice forked = RunFork.choose(row, task.getNormalizedKey(), () -> TaskRootNames.of(folder));
                     boolean asksScripts = NodeScripts.asksScripts(forked.run());
                     String serveMode = forked.branch() != RunFork.Branch.COURSE_COMMAND || !asksScripts && !PhpServe.readsTaskFile(forked.run())
                        ? null
                        : serveMode(folder);
                     RunFork.Choice choice = !asksScripts
                        ? forked
                        : new RunFork.Choice(
                           forked.branch(), NodeScripts.runFor(forked.run(), smallFile(folder, "package.json"), serveMode), forked.rootNames()
                        );
                     TaskProfile.ToolNeed versioned = choice.branch() == RunFork.Branch.COURSE_COMMAND ? ToolVersions.versioned(row) : null;
                     String version = versioned == null
                        ? null
                        : CourseCommandRunner.toolVersion(CourseTools.program(versioned.tool()), folder == null ? null : folder.toString());
                     ApplicationManager.getApplication().invokeLater(() -> {
                        if (choice.branch() == RunFork.Branch.COURSE_COMMAND) {
                           toExecutor(task, choice, folder, serveMode, startedBy, versioned, version);
                        } else if (choice.branch() == RunFork.Branch.NONE) {
                           nothingToRun(task, debug, startedBy);
                        } else {
                           toModule(task, module, debug, startedBy);
                        }
                     }, PluginUnload.EXPIRED);
                  }
               );
         }
      }
   }

   private static void toModule(Task task, TaskRunDebugService module, boolean debug, String startedBy) {
      MentorRunWatch.expect(((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject(), task, debug, startedBy);
      if (debug) {
         module.debugTask(task);
      } else {
         module.runTask(task);
      }
   }

   private static void toExecutor(
      Task task, RunFork.Choice choice, Path folder, String serveMode, String startedBy, TaskProfile.ToolNeed versioned, String version
   ) {
      if (PhpServe.runsNothing(serveMode)) {
         noRunInIde(task, startedBy);
      } else if (choice.run().kind() == TaskProfile.RunKind.PSQL) {
         SqlRunFlow.start(task, folder, startedBy);
      } else {
         Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
         LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         String root = project == null ? null : project.getBasePath();
         CourseCommand command = CourseCommands.forRun(
            choice.run(),
            texts.getString("action.run") + ": " + task.getTitle(),
            folder,
            root,
            choice.rootNames(),
            texts.getString("command.packages.missing"),
            serveMode,
            texts.getString("command.vendor.missing")
         );
         if (command == null) {
            PluginNotifications.warn(texts.getString("command.unsupported.title"), texts.getString("command.unsupported"));
            MentorRunWatch.expect(project, task, false, startedBy);
            MentorRunWatch.refused(project, "wrong_ide", texts.getString("command.unsupported.title"), texts.getString("command.unsupported"));
         } else {
            String found = ToolVersions.shown(version);
            switch (ToolVersions.verdict(versioned, version)) {
               case TOO_OLD:
                  String title = texts.getString("command.node.old.title");
                  String text = String.format(texts.getString("command.node.old"), found, versioned.courseVersion());
                  PluginNotifications.warn(title, text);
                  MentorRunWatch.expect(project, task, false, startedBy);
                  MentorRunWatch.refused(project, "tool_missing", title, text);
                  return;
               case OLDER_THAN_COURSE:
                  command = command.withFirstHeaderLine(String.format(texts.getString("command.node.older"), found, versioned.courseVersion()));
               case FITS:
               case UNKNOWN:
               default:
                  MentorRunWatch.expectCommand(project, task, command, startedBy);
                  CourseCommandRunner.run(project, command);
            }
         }
      }
   }

   static String serveMode(Path folder) {
      return smallFile(folder, SharedFiles.directoryName() + "/task.json");
   }

   private static String smallFile(Path folder, String relative) {
      try {
         Path file = folder.resolve(relative);
         return Files.isRegularFile(file) && Files.size(file) <= 16384L ? Files.readString(file, StandardCharsets.UTF_8) : null;
      } catch (IOException | RuntimeException unreadable) {
         return null;
      }
   }

   private static void noRunInIde(Task task, String startedBy) {
      LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginNotifications.inform(texts.getString("command.norun.title"), texts.getString("command.norun"));
      Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
      MentorRunWatch.expect(project, task, false, startedBy);
      MentorRunWatch.refused(project, "no_entry", texts.getString("command.norun.title"), texts.getString("command.norun"));
   }

   private static void nothingToRun(Task task, boolean debug, String startedBy) {
      LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginNotifications.inform(texts.getString("command.nothing.title"), texts.getString("command.nothing"));
      Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
      MentorRunWatch.expect(project, task, debug, startedBy);
      MentorRunWatch.refused(project, "no_entry", texts.getString("command.nothing.title"), texts.getString("command.nothing"));
   }
}
