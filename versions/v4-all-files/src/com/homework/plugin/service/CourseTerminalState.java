package com.homework.plugin.service;

import com.homework.plugin.client.dto.user.ProfessionName;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.shared.SharedFiles;
import com.homework.plugin.task.CourseTools;
import com.homework.plugin.task.ShellTerminal;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.task.TaskProfiles;
import com.homework.plugin.task.ToolLookup;
import com.homework.plugin.task.ToolPath;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.intellij.ide.BrowserUtil;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

public final class CourseTerminalState {
   static final String GIT_BASH_MISSING = "terminal.git.bash.missing";
   static final String GIT_BASH_FOUND = "terminal.git.bash.found";
   static final String GIT_BASH_MISSING_MUTED = "com.homework.plugin.terminal.gitBashMissing.doNotRemind";
   private static final CourseTerminalState IDE = new CourseTerminalState(new CourseTerminalState.IdeSources());
   private final CourseTerminalState.Sources sources;
   private final ShellTerminal.GitBashLookup gitBash;
   private final AtomicBoolean gitBashMissingTold = new AtomicBoolean();
   private final AtomicBoolean gitBashMissingWithdrawn = new AtomicBoolean();
   private final AtomicBoolean gitBashMissingRetried = new AtomicBoolean();
   private final AtomicReference<ShellTerminal.Choice> lastCourseTab = new AtomicReference<>();

   private CourseTerminalState(CourseTerminalState.Sources sources) {
      this.sources = sources;
      this.gitBash = new ShellTerminal.GitBashLookup(sources::environment, sources::isFile, sources::nowMillis);
   }

   public static CourseTerminalState get() {
      return IDE;
   }

   public static CourseTerminalState of(CourseTerminalState.Sources sources) {
      return new CourseTerminalState(sources);
   }

   public CourseTerminalState.Tab tab(Project project) {
      boolean ours = this.isOurProject(project);
      return new CourseTerminalState.Tab(ours, ours ? this.standard() : ShellTerminal.Standard.NONE);
   }

   public boolean standardApplies() {
      return this.standard().applies();
   }

   private ShellTerminal.Standard standard() {
      return ShellTerminal.standardFor(this.sources.professionName(), this.sources.currentTaskKey(), this.sources.shellCoursesSwitch());
   }

   public String projectRoot(Project project) {
      return this.sources.projectRoot(project);
   }

   public String currentTaskFolder() {
      return this.sources.currentTaskFolder();
   }

   public boolean isFolder(String path) {
      return path != null && this.sources.isFolder(path);
   }

   public List<String> courseToolFolders(Map<String, String> tabEnvironment) {
      List<String> programs = this.tabPrograms();
      return programs.isEmpty() ? List.of() : ToolLookup.folders(programs, this.tabMachine(tabEnvironment));
   }

   public List<String> tabPrograms() {
      TaskProfiles.Switches switches = TaskProfiles.Switches.of(this.sources.shellCoursesSwitch(), null);
      return CourseTools.terminalPrograms(
         TaskProfiles.forCourse(TaskProfileRows.TABLE, this.sources.professionName(), switches).tools(),
         TaskProfiles.forKey(TaskProfileRows.TABLE, this.sources.currentTaskKey(), switches).tools(),
         ToolLookup.Os.WINDOWS
      );
   }

   ToolLookup.Machine tabMachine(Map<String, String> tabEnvironment) {
      return new ToolLookup.Machine(
         ToolLookup.Os.WINDOWS,
         name -> ToolPath.variable(tabEnvironment, name, ToolLookup.Os.WINDOWS),
         this.sources.userHome(),
         this.sources.sharedDirectory(),
         this.sources.windowsUserPath(),
         this.sources::isProgramFile,
         this.sources::subfolders
      );
   }

   public void tabDecided(ShellTerminal.Choice choice) {
      if (ShellTerminal.aboutCourseTab(choice)) {
         this.lastCourseTab.set(choice);
      }
   }

   public ShellTerminal.Choice expectedTab(Project project, boolean windows) {
      CourseTerminalState.Tab tab = this.tab(project);
      return ShellTerminal.expectedTab(windows, tab.ours(), tab.standard(), this.lastCourseTab.get(), this::gitBash);
   }

   public String gitBash() {
      return this.gitBash.find();
   }

   public void noticeFor(ShellTerminal.Choice choice, Project project) {
      try {
         boolean told = this.gitBashMissingTold.get();
         int[] var10000 = <unrepresentable>.$SwitchMap$com$homework$plugin$task$ShellTerminal$GitBashNotice;
         boolean var10003 = this.gitBashMissingWithdrawn.get();
         CourseTerminalState.Sources var10004 = this.sources;
         Objects.requireNonNull(this.sources);
         switch (var10000[ShellTerminal.notice(choice, told, var10003, var10004::gitBashMissingMuted).ordinal()]) {
            case 1:
               if (this.gitBashMissingTold.compareAndSet(false, true)) {
                  this.gitBashMissingWithdrawn.set(false);
                  this.tellGitBashMissingOrForget(project);
               }
               break;
            case 2:
               this.gitBashFound();
            case 3:
         }
      } catch (RuntimeException failure) {
         Failures.logUnlessCancelled(this.log(), "Cannot update the Git for Windows notice", failure);
      }
   }

   private void tellGitBashMissingOrForget(Project project) {
      boolean shown = false;

      try {
         shown = this.sources.tellGitBashMissing(project, this::gitBashMissingGone);
      } finally {
         if (!shown && this.gitBashMissingRetried.compareAndSet(false, true)) {
            this.gitBashMissingTold.set(false);
         }
      }
   }

   private void gitBashMissingGone() {
      this.gitBashMissingTold.set(false);
   }

   public String recheckGitBash(Project project) {
      String found = this.gitBash.find();
      this.log().log(Level.INFO, "Git Bash checked again on request: " + (found != null ? found : "not found"));
      if (found == null) {
         if (!this.sources.gitBashMissingMuted()) {
            this.sources.tellGitBashStillMissing(project, this::gitBashMissingGone);
         }
      } else if (this.gitBashFound()) {
         this.sources.tellGitBashFound();
      }

      return found;
   }

   public void muteGitBashMissing() {
      this.sources.setGitBashMissingMuted(true);
      this.log().log(Level.INFO, "Git for Windows notice muted by the student");
   }

   private boolean gitBashFound() {
      boolean first = this.gitBashMissingWithdrawn.compareAndSet(false, true);
      this.sources.withdrawGitBashMissing();
      this.sources.setGitBashMissingMuted(false);
      return first;
   }

   static List<PluginNotifications.Button> gitBashMissingButtons(Function<String, String> text, Runnable download, Runnable recheck, Runnable mute) {
      return List.of(
         new PluginNotifications.Button(text.apply("terminal.git.bash.recheck"), recheck, false),
         new PluginNotifications.Button(text.apply("terminal.git.bash.download"), download, false),
         new PluginNotifications.Button(text.apply("terminal.git.bash.mute"), mute, true)
      );
   }

   public List<String> fallbackTabCommand(Project project, boolean customizer, boolean windows) {
      if (!customizer && windows) {
         CourseTerminalState.Tab tab = this.tab(project);
         String[] bash = new String[1];
         ShellTerminal.Choice choice = ShellTerminal.decideForDefaultShell(true, tab.ours(), tab.standard(), () -> bash[0] = this.gitBash());
         this.noticeFor(choice, project);
         return ShellTerminal.tabCommand(customizer, choice, bash[0]);
      } else {
         return null;
      }
   }

   public Logger log() {
      return this.sources.log();
   }

   private boolean isOurProject(Project project) {
      return this.sources.isCourseProject(project);
   }

   static final class IdeSources implements CourseTerminalState.Sources {
      @Override
      public boolean isCourseProject(Project project) {
         return ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).isCurrentProjectEqualToNeeded(project);
      }

      @Override
      public String projectRoot(Project project) {
         return project == null ? null : project.getBasePath();
      }

      @Override
      public String professionName() {
         return ProfessionName.of(settings().getMeProfile());
      }

      @Override
      public String currentTaskKey() {
         Task task = currentTask();
         return task != null ? task.getKey() : settings().getCurrentTaskKey();
      }

      @Override
      public String currentTaskFolder() {
         Task task = currentTask();
         if (task != null && task.getKey() != null) {
            TaskFilesService files = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
               .getService(TaskFilesService.class);
            return files == null ? null : files.getTaskFilesRootPath(task).toString();
         } else {
            return null;
         }
      }

      @Override
      public String shellCoursesSwitch() {
         return System.getProperty("javarush.plugin.shell-courses");
      }

      @Override
      public String environment(String name) {
         return System.getenv(name);
      }

      @Override
      public boolean isFile(String path) {
         try {
            return Files.isRegularFile(Path.of(path));
         } catch (InvalidPathException e) {
            return false;
         }
      }

      @Override
      public boolean isFolder(String path) {
         try {
            return Files.isDirectory(Path.of(path));
         } catch (InvalidPathException e) {
            return false;
         }
      }

      @Override
      public long nowMillis() {
         return System.currentTimeMillis();
      }

      @Override
      public String userHome() {
         return System.getProperty("user.home");
      }

      @Override
      public String sharedDirectory() {
         return SharedFiles.directoryName();
      }

      @Override
      public String windowsUserPath() {
         return WindowsUserPath.read();
      }

      @Override
      public List<String> subfolders(String folder) {
         try (Stream<Path> children = Files.list(Path.of(folder))) {
            return children.filter(x$0 -> Files.isDirectory(x$0)).map(child -> child.getFileName().toString()).toList();
         } catch (IOException | InvalidPathException failure) {
            return List.of();
         }
      }

      @Override
      public boolean isProgramFile(String path) {
         return this.isFile(path);
      }

      @Override
      public boolean tellGitBashMissing(Project project, Runnable goneWithProject) {
         return warnGitBashMissing(project, "terminal.git.bash.missing", goneWithProject);
      }

      @Override
      public void tellGitBashStillMissing(Project project, Runnable goneWithProject) {
         warnGitBashMissing(project, "terminal.git.bash.still.missing", goneWithProject);
      }

      @Override
      public void withdrawGitBashMissing() {
         PluginNotifications.expire("terminal.git.bash.missing");
      }

      @Override
      public void tellGitBashFound() {
         LocalizationService localizer = localizer();
         PluginNotifications.informOnce(
            "terminal.git.bash.found", localizer.getString("terminal.git.bash.found.title"), localizer.getString("terminal.git.bash.found")
         );
      }

      @Override
      public boolean gitBashMissingMuted() {
         return PropertiesComponent.getInstance().getBoolean("com.homework.plugin.terminal.gitBashMissing.doNotRemind", false);
      }

      @Override
      public void setGitBashMissingMuted(boolean muted) {
         PropertiesComponent.getInstance().setValue("com.homework.plugin.terminal.gitBashMissing.doNotRemind", muted);
      }

      private static boolean warnGitBashMissing(Project project, String textKey, Runnable goneWithProject) {
         LocalizationService localizer = localizer();
         return PluginNotifications.warnOnceIn(
            project,
            "terminal.git.bash.missing",
            localizer.getString("terminal.git.bash.missing.title"),
            localizer.getString(textKey),
            gitBashMissingButtons(localizer, project),
            goneWithProject
         );
      }

      private static List<PluginNotifications.Button> gitBashMissingButtons(LocalizationService localizer, Project project) {
         return CourseTerminalState.gitBashMissingButtons(
            localizer::getString,
            () -> BrowserUtil.browse("https://git-scm.com/install/windows"),
            () -> ApplicationManager.getApplication().executeOnPooledThread(() -> recheckInBackground(project)),
            () -> CourseTerminalState.IDE.muteGitBashMissing()
         );
      }

      private static void recheckInBackground(Project project) {
         try {
            CourseTerminalState.IDE.recheckGitBash(project);
         } catch (RuntimeException failure) {
            Failures.logUnlessCancelled(CourseTerminalState.IDE.log(), "Cannot check for Git Bash again", failure);
         }
      }

      private static LocalizationService localizer() {
         return (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      }

      @Override
      public Logger log() {
         return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
      }

      private static Task currentTask() {
         TaskDispatcher dispatcher = (TaskDispatcher)ApplicationManager.getApplication().getServiceIfCreated(TaskDispatcher.class);
         return dispatcher == null ? null : dispatcher.peekCurrentTask();
      }

      private static PropertiesPersistenceService settings() {
         return (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      }
   }

   public interface Sources {
      boolean isCourseProject(Project var1);

      String projectRoot(Project var1);

      String professionName();

      String currentTaskKey();

      String currentTaskFolder();

      String shellCoursesSwitch();

      String environment(String var1);

      boolean isFile(String var1);

      boolean isFolder(String var1);

      long nowMillis();

      String userHome();

      String sharedDirectory();

      String windowsUserPath();

      List<String> subfolders(String var1);

      boolean isProgramFile(String var1);

      boolean tellGitBashMissing(Project var1, Runnable var2);

      void tellGitBashStillMissing(Project var1, Runnable var2);

      void withdrawGitBashMissing();

      void tellGitBashFound();

      boolean gitBashMissingMuted();

      void setGitBashMissingMuted(boolean var1);

      Logger log();
   }

   public record Tab(boolean ours, ShellTerminal.Standard kind) {
      public boolean standard() {
         return this.kind.applies();
      }
   }
}
