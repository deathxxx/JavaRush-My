package com.homework.plugin.service;

import com.homework.plugin.client.dto.user.ProfessionName;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.task.CourseTools;
import com.homework.plugin.task.CourseToolsSession;
import com.homework.plugin.task.ShellTerminal;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskProfile;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.task.TaskProfiles;
import com.homework.plugin.task.ToolLookup;
import com.homework.plugin.task.ToolPath;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.intellij.execution.configurations.GeneralCommandLine;
import com.intellij.ide.BrowserUtil;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class CourseToolsNotice {
   private static final CourseToolsNotice IDE = new CourseToolsNotice();
   static final String MISSING = "course.tool.missing.";
   static final String FOUND = "course.tool.found.";
   private final CourseToolsSession session = new CourseToolsSession(new CourseToolsNotice.IdeFlags());

   private CourseToolsNotice() {
   }

   public static CourseToolsNotice get() {
      return IDE;
   }

   public void checkCourse(Project project) {
      if (project != null && !project.isDisposed()) {
         ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
               this.checkCourseNow(project);
            } catch (RuntimeException failure) {
               Failures.logUnlessCancelled(log(), "Cannot check the programs of the course", failure);
            }
         });
      }
   }

   private void checkCourseNow(Project project) {
      String course = ProfessionName.of(settings().getMeProfile());
      TaskProfile row = TaskProfiles.forCourse(TaskProfileRows.TABLE, course, TaskProfiles.Switches.read());
      ToolLookup.Os os = CourseCommandRunner.os();
      List<TaskProfile.ToolNeed> needs = CourseTools.toCheck(row.tools(), TaskProfile.When.MODULE_1, os);
      if (!needs.isEmpty()) {
         ToolLookup.Machine machine = CourseCommandRunner.lookupMachine(new GeneralCommandLine().getEffectiveEnvironment());
         List<TaskProfile.Tool> missing = new ArrayList<>();

         for (TaskProfile.ToolNeed need : needs) {
            String found = ToolLookup.find(SqlSettings.program(CourseTools.program(need.tool()), machine), machine, null);
            log().log(Level.INFO, "Course program: " + course + " / " + need.tool().profileValue() + " -> " + (found != null ? found : "not found"));
            if (found == null) {
               missing.add(need.tool());
            }
         }

         this.decide(project, row, tools(needs), missing, false);
      }
   }

   public void afterRun(Project project, List<String> missingPrograms) {
      if (!missingPrograms.isEmpty() && project != null && !project.isDisposed()) {
         try {
            TaskProfile row = TaskProfileRows.forKey(currentTaskKey());
            List<TaskProfile.Tool> missing = tools(CourseTools.missingAtRun(row.tools(), missingPrograms, CourseCommandRunner.os()));
            if (!missing.isEmpty()) {
               this.decide(project, row, missing, missing, false);
            }
         } catch (RuntimeException failure) {
            Failures.logUnlessCancelled(log(), "Cannot tell about the missing program of the course", failure);
         }
      }
   }

   private void decide(final Project project, final TaskProfile row, List<TaskProfile.Tool> checked, List<TaskProfile.Tool> missing, boolean asked) {
      this.session.decide(row.family(), row.tools(), checked, missing, asked, new CourseToolsSession.Screen() {
         @Override
         public boolean show(List<TaskProfile.ToolNeed> list, boolean still, Runnable goneWithProject) {
            return CourseToolsNotice.this.tellMissing(project, row, list, still, goneWithProject);
         }

         @Override
         public void withdraw() {
            PluginNotifications.expire("course.tool.missing." + row.family());
         }
      });
   }

   private boolean tellMissing(Project project, TaskProfile row, List<TaskProfile.ToolNeed> list, boolean still, Runnable goneWithProject) {
      String title = CourseTools.title(text("course.tool.missing.title"), text("course.tool.missing.title.many"), tools(list));
      String body = CourseTools.missingText(
         text("course.tool.missing.lecture"),
         text("course.tool.missing.installer"),
         text(still ? "course.tool.still.missing" : "course.tool.missing.tail"),
         list
      );
      return PluginNotifications.warnOnceIn(
         "com.homework.plugin.notifications.programs",
         project,
         "course.tool.missing." + row.family(),
         title,
         body,
         this.buttons(project, row, list),
         goneWithProject
      );
   }

   private List<PluginNotifications.Button> buttons(Project project, TaskProfile row, List<TaskProfile.ToolNeed> list) {
      List<PluginNotifications.Button> buttons = new ArrayList<>();

      for (CourseTools.Button button : CourseTools.buttons(list, tool -> false)) {
         switch (button) {
            case RECHECK:
               buttons.add(
                  new PluginNotifications.Button(
                     text("course.tool.recheck"),
                     () -> ApplicationManager.getApplication().executeOnPooledThread(() -> this.recheck(project, row, list)),
                     false
                  )
               );
               break;
            case HOW_TO:
               buttons.add(new PluginNotifications.Button(text("course.tool.howto"), () -> {
                  for (String page : CourseTools.installPages(list)) {
                     BrowserUtil.browse(page);
                  }
               }, false));
               break;
            case MUTE:
               buttons.add(new PluginNotifications.Button(text("course.tool.mute"), () -> this.mute(row.family(), list), true));
            case DOWNLOAD:
         }
      }

      if (tools(list).contains(TaskProfile.Tool.POSTGRESQL)) {
         buttons.add(new PluginNotifications.Button(text("sql.settings"), () -> SqlSettings.open(project), false));
      }

      return buttons;
   }

   private void recheck(Project project, TaskProfile row, List<TaskProfile.ToolNeed> list) {
      try {
         Map<String, String> environment = new GeneralCommandLine().getEffectiveEnvironment();
         ToolLookup.Machine machine = CourseCommandRunner.lookupMachine(environment);
         ToolLookup.Os os = machine.os();
         ShellTerminal.Choice nextTab = os == ToolLookup.Os.WINDOWS ? CourseTerminalState.get().expectedTab(project, true) : ShellTerminal.Choice.NOT_WINDOWS;
         List<String> tabPrograms = os == ToolLookup.Os.WINDOWS ? CourseTerminalState.get().tabPrograms() : List.of();
         List<TaskProfile.Tool> missing = new ArrayList<>();
         List<CourseTools.FoundProgram> found = new ArrayList<>();

         for (TaskProfile.ToolNeed need : list) {
            String program = CourseTools.program(need.tool());
            String path = ToolLookup.find(SqlSettings.program(program, machine), machine, null);
            log().log(Level.INFO, "Course program checked again on request: " + need.tool().profileValue() + " -> " + (path != null ? path : "not found"));
            if (path == null) {
               missing.add(need.tool());
            } else {
               String folder = ToolLookup.parentOf(path, os);
               found.add(
                  new CourseTools.FoundProgram(
                     need.tool(), folder, CourseTools.found(os, nextTab, tabPrograms.contains(program), ToolPath.has(environment, folder, os))
                  )
               );
            }
         }

         this.decide(project, row, tools(list), missing, true);
         if (!found.isEmpty()) {
            List<TaskProfile.Tool> foundTools = found.stream().map(CourseTools.FoundProgram::tool).toList();
            PluginNotifications.informOnceIn(
               "com.homework.plugin.notifications.programs",
               project,
               "course.tool.found." + row.family(),
               CourseTools.title(text("course.tool.found.title"), text("course.tool.found.title.many"), foundTools),
               CourseTools.foundText(CourseToolsNotice::foundTemplate, found)
            );
         }
      } catch (RuntimeException failure) {
         Failures.logUnlessCancelled(log(), "Cannot check the programs of the course again", failure);
      }
   }

   private static String foundTemplate(CourseTools.Found kind) {
      return text(switch (kind) {
         case IN_PATH -> "course.tool.found";
         case NEW_TAB -> "course.tool.found.newtab";
         case RESTART_IDE -> "course.tool.found.restart";
         case SHELL_PROFILE -> "course.tool.found.profile";
      });
   }

   private void mute(String course, List<TaskProfile.ToolNeed> list) {
      this.session.mute(course, list);
      log().log(Level.INFO, "Course program notice muted by the student: " + tools(list));
   }

   private static List<TaskProfile.Tool> tools(List<TaskProfile.ToolNeed> needs) {
      return needs.stream().map(TaskProfile.ToolNeed::tool).toList();
   }

   static String currentTaskKey() {
      TaskDispatcher dispatcher = (TaskDispatcher)ApplicationManager.getApplication().getServiceIfCreated(TaskDispatcher.class);
      Task task = dispatcher == null ? null : dispatcher.peekCurrentTask();
      return task != null ? task.getKey() : settings().getCurrentTaskKey();
   }

   static PropertiesPersistenceService settings() {
      return (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
   }

   private static String text(String key) {
      return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString(key);
   }

   private static Logger log() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }

   private static final class IdeFlags implements CourseToolsSession.Flags {
      @Override
      public boolean get(String key) {
         return PropertiesComponent.getInstance().getBoolean(key, false);
      }

      @Override
      public void set(String key, boolean value) {
         PropertiesComponent.getInstance().setValue(key, value);
      }
   }
}
