package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public final class ShellTerminal {
   private static final TaskProfileTable PROFILES = TaskProfileRows.TABLE;
   static final String DEFAULT_WINDOWS_SHELL = "powershell.exe";
   private static final List<String> POWERSHELL_INTEGRATION = List.of("-NoExit", "-ExecutionPolicy", "Bypass", "-File");
   private static final String POWERSHELL_SCRIPT = "powershell-integration.ps1";
   public static final String BASH_INTEGRATION = "shell-integrations/bash/bash-integration.bash";
   static final String BLOCKS_REWORKED = "INTELLIJ_TERMINAL_COMMAND_BLOCKS_REWORKED";
   static final String BLOCKS_GEN1 = "INTELLIJ_TERMINAL_COMMAND_BLOCKS";
   static final String COMMAND_END_MARKER = "JETBRAINS_INTELLIJ_COMMAND_END_MARKER";
   static final String GIT_CEILING = "GIT_CEILING_DIRECTORIES";
   static final String MSYS_NO_PATHCONV = "MSYS_NO_PATHCONV";
   static final String GIT_CONFIG_COUNT = "GIT_CONFIG_COUNT";
   static final String QUOTE_PATH = "core.quotepath";
   static final String AUTO_CRLF = "core.autocrlf";
   public static final String RC_INTEGRATION_SCRIPT = "JR_INTEGRATION_SCRIPT";
   public static final String RC_TASK_DIR = "JR_TASK_DIR";
   public static final String RC_NEXT_ZDOTDIR = "JR_ZDOTDIR";
   static final String ZDOTDIR = "ZDOTDIR";
   private static final Set<String> SHELL_FLAGS = Set.of("-l", "--login", "-i");
   private static final Pattern LEVEL_SEGMENT = Pattern.compile("level[0-9]+");
   private static final Pattern TASK_SEGMENT = Pattern.compile("task[0-9]+|project");
   public static final String GIT_FOR_WINDOWS_PAGE = "https://git-scm.com/install/windows";

   private ShellTerminal() {
   }

   public static boolean standardApplies(String professionName, String taskKey, String rawSwitch) {
      return standardFor(professionName, taskKey, rawSwitch).applies();
   }

   public static ShellTerminal.Standard standardFor(String professionName, String taskKey, String rawSwitch) {
      TaskProfiles.Switches switches = TaskProfiles.Switches.of(rawSwitch, null);
      ShellTerminal.Standard byCourse = TaskProfiles.forCourse(PROFILES, professionName, switches).terminal();
      ShellTerminal.Standard byTask = TaskProfiles.forKey(PROFILES, taskKey, switches).terminal();
      return TaskProfiles.strongerTerminal(byCourse, byTask);
   }

   public static ShellTerminal.Choice decide(
      boolean windows, boolean ourProject, boolean standard, List<String> command, Map<String, String> environment, Supplier<String> gitBash
   ) {
      if (!windows) {
         return ShellTerminal.Choice.NOT_WINDOWS;
      } else if (!ourProject) {
         return ShellTerminal.Choice.NOT_OUR_PROJECT;
      } else if (!standard) {
         return ShellTerminal.Choice.STANDARD_OFF;
      } else {
         boolean ownGitBash = isOwnGitBashCommand(command);
         if (!ownGitBash && !isDefaultShellCommand(command)) {
            return ShellTerminal.Choice.NOT_DEFAULT_SHELL;
         } else if (environment != null && environment.containsKey("INTELLIJ_TERMINAL_COMMAND_BLOCKS")) {
            return ShellTerminal.Choice.GEN1_BLOCKS;
         } else if (ownGitBash) {
            return ShellTerminal.Choice.INTEGRATE;
         } else {
            return gitBash.get() == null ? ShellTerminal.Choice.NO_GIT_BASH : ShellTerminal.Choice.REPLACE;
         }
      }
   }

   static boolean isOwnGitBashCommand(List<String> command) {
      if (command != null && command.size() == 1 && command.get(0) != null) {
         String path = command.get(0).replace('/', '\\');
         if (isAbsoluteWindowsPath(path) && acceptable(path)) {
            String folders = path.substring(0, path.length() - "\\bin\\bash.exe".length()).toLowerCase(Locale.ROOT);

            for (String folder : folders.split("\\\\")) {
               if (folder.startsWith("git") || folder.endsWith("git")) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static ShellTerminal.Choice decideForDefaultShell(boolean windows, boolean ourProject, boolean standard, Supplier<String> gitBash) {
      return decide(windows, ourProject, standard, List.of("powershell.exe"), Map.of(), gitBash);
   }

   public static List<String> tabCommand(boolean customizerRegistered, ShellTerminal.Choice choice, String gitBash) {
      return !customizerRegistered && choice == ShellTerminal.Choice.REPLACE && gitBash != null ? command(gitBash, null) : null;
   }

   static boolean isDefaultShellCommand(List<String> command) {
      if (command != null && !command.isEmpty() && "powershell.exe".equals(command.get(0))) {
         if (command.size() == 1) {
            return true;
         } else if (command.size() == 2 + POWERSHELL_INTEGRATION.size() && command.subList(1, 1 + POWERSHELL_INTEGRATION.size()).equals(POWERSHELL_INTEGRATION)
            )
          {
            String script = command.get(command.size() - 1);
            return script != null && fileName(script).equalsIgnoreCase("powershell-integration.ps1");
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static String findGitBash(Function<String, String> environment, Predicate<String> isFile) {
      String fixed = findFixedGitBash(environment, isFile);
      return fixed != null ? fixed : findGitBashInPath(environment, isFile);
   }

   static String findFixedGitBash(Function<String, String> environment, Predicate<String> isFile) {
      List<String> candidates = new ArrayList<>();
      addUnder(candidates, environment.apply("LOCALAPPDATA"), "Programs\\Git\\bin\\bash.exe");
      addUnder(candidates, environment.apply("ProgramFiles"), "Git\\bin\\bash.exe");
      return firstFile(candidates, isFile);
   }

   static String findGitBashInPath(Function<String, String> environment, Predicate<String> isFile) {
      List<String> candidates = new ArrayList<>();
      String path = environment.apply("PATH");
      if (path != null) {
         for (String entry : path.split(";")) {
            String folder = unquote(entry.trim());
            if (isAbsoluteWindowsPath(folder) && !folder.contains("%")) {
               folder = trimSeparators(folder.replace('/', '\\'));
               if (isFile.test(join(folder, "git.exe"))) {
                  String up = folder;

                  for (int level = 0; level <= 3 && up != null; level++) {
                     candidates.add(join(up, "bin\\bash.exe"));
                     up = parent(up);
                  }
               }
            }
         }
      }

      return firstFile(candidates, isFile);
   }

   private static String firstFile(List<String> candidates, Predicate<String> isFile) {
      for (String candidate : candidates) {
         if (acceptable(candidate) && isFile.test(candidate)) {
            return candidate;
         }
      }

      return null;
   }

   public static List<String> command(String gitBash, String integrationScript) {
      return integrationScript != null && !integrationScript.isBlank()
         ? List.of(gitBash, "--rcfile", integrationScript.replace('\\', '/'), "-i")
         : List.of(gitBash, "--login", "-i");
   }

   public static List<String> integrated(List<String> command, String integrationScript) {
      return integrationScript != null && !integrationScript.isBlank()
         ? List.of(command.get(0), "--rcfile", integrationScript.replace('\\', '/'), "-i")
         : command;
   }

   public static void adjustEnvironment(Map<String, String> environment, String ceiling, ShellTerminal.Standard standard) {
      environment.put("LOGIN_SHELL", "1");
      environment.put("CHERE_INVOKING", "1");
      environment.putIfAbsent("TERM", "xterm-256color");
      if (standard == ShellTerminal.Standard.SHELL_COURSE) {
         environment.putIfAbsent("MSYS_NO_PATHCONV", "1");
      }

      addGitConfig(environment, "core.quotepath", "false");
      addGitConfig(environment, "core.autocrlf", "input");
      environment.remove("INTELLIJ_TERMINAL_COMMAND_BLOCKS");
      environment.remove("JETBRAINS_INTELLIJ_COMMAND_END_MARKER");
      if (ceiling != null) {
         String present = environment.get("GIT_CEILING_DIRECTORIES");
         if (present != null && !present.isBlank()) {
            if (!List.of(present.split(";")).contains(ceiling)) {
               environment.put("GIT_CEILING_DIRECTORIES", ceiling + ";" + present);
            }
         } else {
            environment.put("GIT_CEILING_DIRECTORIES", ceiling);
         }
      }
   }

   static void addGitConfig(Map<String, String> environment, String key, String value) {
      String rawCount = environment.get("GIT_CONFIG_COUNT");
      int count;
      if (rawCount != null && !rawCount.isEmpty()) {
         if (!rawCount.matches("[0-9]{1,6}")) {
            return;
         }

         count = Integer.parseInt(rawCount);
      } else {
         count = 0;
      }

      for (int i = 0; i < count; i++) {
         if (key.equalsIgnoreCase(environment.get("GIT_CONFIG_KEY_" + i))) {
            return;
         }
      }

      environment.put("GIT_CONFIG_KEY_" + count, key);
      environment.put("GIT_CONFIG_VALUE_" + count, value);
      environment.put("GIT_CONFIG_COUNT", String.valueOf(count + 1));
   }

   public static String ceilingFor(String workingDirectory, String taskFolder) {
      if (workingDirectory != null && taskFolder != null && !workingDirectory.isBlank() && !taskFolder.isBlank()) {
         String folder = trimSlashes(taskFolder.replace('\\', '/'));
         String dir = trimSlashes(workingDirectory.replace('\\', '/'));
         String lowerFolder = folder.toLowerCase(Locale.ROOT);
         String lowerDir = dir.toLowerCase(Locale.ROOT);
         if (!lowerDir.equals(lowerFolder) && !lowerDir.startsWith(lowerFolder + "/")) {
            return null;
         }

         int slash = folder.lastIndexOf(47);
         return slash > 0 ? folder.substring(0, slash) : null;
      } else {
         return null;
      }
   }

   public static String defaultFolder(boolean ourProject, boolean standard, String taskFolder, boolean folderExists) {
      return ourProject && standard && taskFolder != null && folderExists ? taskFolder : null;
   }

   public static String rcFile(String wrapper, String integrationScript) {
      return wrapper != null && !wrapper.isBlank() ? wrapper : integrationScript;
   }

   public static ShellTerminal.PosixTab posixTab(List<String> command) {
      if (command != null && !command.isEmpty()) {
         for (String part : command) {
            if (part == null) {
               return null;
            }
         }

         String name = fileName(command.get(0));
         List<String> args = command.subList(1, command.size());
         if ("zsh".equals(name)) {
            return SHELL_FLAGS.containsAll(args) ? new ShellTerminal.PosixTab(ShellTerminal.Shell.ZSH, null, false) : null;
         } else if (!"bash".equals(name)) {
            return null;
         } else if (args.size() >= 2
            && "--rcfile".equals(args.get(0))
            && isBashIntegrationScript(args.get(1))
            && Set.of("-i").containsAll(args.subList(2, args.size()))) {
            return new ShellTerminal.PosixTab(ShellTerminal.Shell.BASH, args.get(1), false);
         } else {
            return !SHELL_FLAGS.containsAll(args)
               ? null
               : new ShellTerminal.PosixTab(ShellTerminal.Shell.BASH, null, args.contains("-l") || args.contains("--login"));
         }
      } else {
         return null;
      }
   }

   private static boolean isBashIntegrationScript(String path) {
      return path.replace('\\', '/').endsWith("/shell-integrations/bash/bash-integration.bash");
   }

   public static ShellTerminal.PlusFolder plusFolder(ShellTerminal.StartDirectory answer, Predicate<String> isFolder) {
      if (answer != null && !opensIn(answer.own(), isFolder)) {
         String byDefault = answer.defaultFolder();
         return opensIn(byDefault, isFolder) ? ShellTerminal.PlusFolder.of(byDefault) : ShellTerminal.PlusFolder.ROOT;
      } else {
         return ShellTerminal.PlusFolder.NONE;
      }
   }

   private static boolean opensIn(String path, Predicate<String> isFolder) {
      return !isBlank(path) && path.startsWith("/") && isFolder.test(path);
   }

   public static String folderToEnter(
      ToolLookup.Os os,
      ShellTerminal.Shell shell,
      String workingDirectory,
      String projectRoot,
      String taskFolder,
      boolean taskFolderExists,
      Supplier<ShellTerminal.PlusFolder> plusFolder
   ) {
      if (os == null || shell == null || !taskFolderExists || isBlank(workingDirectory) || isBlank(projectRoot) || isBlank(taskFolder)) {
         return null;
      }

      if (os == ToolLookup.Os.WINDOWS) {
         return shell == ShellTerminal.Shell.BASH ? fromProjectRoot(workingDirectory, projectRoot, taskFolder) : null;
      }

      if (shell != ShellTerminal.Shell.BASH && shell != ShellTerminal.Shell.ZSH) {
         return null;
      }

      boolean ignoreCase = os == ToolLookup.Os.MAC;
      String dir = posixComparable(workingDirectory, ignoreCase);
      String root = posixComparable(projectRoot, ignoreCase);
      String task = posixComparable(taskFolder, ignoreCase);
      if (!task.equals(root) && !within(dir, task)) {
         if (dir.equals(root) || within(dir, root) && inTaskFolder(dir.substring(root.endsWith("/") ? root.length() : root.length() + 1))) {
            ShellTerminal.PlusFolder plus = plusFolder == null ? ShellTerminal.PlusFolder.ROOT : plusFolder.get();
            if (plus != null && plus != ShellTerminal.PlusFolder.NONE) {
               return dir.equals(posixComparable(plus.folder() == null ? projectRoot : plus.folder(), ignoreCase)) ? taskFolder : null;
            } else {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static String fromProjectRoot(String workingDirectory, String projectRoot, String taskFolder) {
      String dir = comparable(workingDirectory);
      return dir.equals(comparable(projectRoot)) && !dir.equals(comparable(taskFolder)) ? taskFolder : null;
   }

   private static boolean inTaskFolder(String relative) {
      String[] segments = relative.split("/");

      for (int i = 0; i + 1 < segments.length; i++) {
         if (LEVEL_SEGMENT.matcher(segments[i]).matches() && TASK_SEGMENT.matcher(segments[i + 1]).matches()) {
            return true;
         }
      }

      return false;
   }

   private static boolean within(String dir, String base) {
      return dir.equals(base) || dir.startsWith(base.endsWith("/") ? base : base + "/");
   }

   private static String posixComparable(String path, boolean ignoreCase) {
      String trimmed = trimSlashes(path);
      return ignoreCase ? trimmed.toLowerCase(Locale.ROOT) : trimmed;
   }

   public static List<String> posixLayer(ShellTerminal.PosixTab tab, List<String> command, Map<String, String> environment, String layer, String folder) {
      if (tab != null && command != null && !command.isEmpty() && !isBlank(layer) && !isBlank(folder)) {
         String next = environment.get("ZDOTDIR");
         if (tab.shell() == ShellTerminal.Shell.ZSH && layer.equals(next)) {
            return null;
         }

         if (tab.shell() != ShellTerminal.Shell.ZSH && tab.shell() != ShellTerminal.Shell.BASH) {
            return null;
         }

         environment.remove("JR_INTEGRATION_SCRIPT");
         environment.remove("JR_TASK_DIR");
         environment.remove("JR_ZDOTDIR");
         environment.put("JR_TASK_DIR", folder);
         if (tab.shell() == ShellTerminal.Shell.ZSH) {
            if (!isBlank(next)) {
               environment.put("JR_ZDOTDIR", next);
            }

            environment.put("ZDOTDIR", layer);
            return command;
         } else {
            if (!isBlank(tab.integrationScript())) {
               environment.put("JR_INTEGRATION_SCRIPT", tab.integrationScript());
            }

            if (tab.login()) {
               environment.put("LOGIN_SHELL", "1");
            }

            return List.of(command.get(0), "--rcfile", layer, "-i");
         }
      } else {
         return null;
      }
   }

   public static void rcEnvironment(Map<String, String> environment, String wrapper, String integrationScript, String folderToEnter) {
      environment.remove("JR_INTEGRATION_SCRIPT");
      environment.remove("JR_TASK_DIR");
      if (!isBlank(wrapper)) {
         if (!isBlank(integrationScript)) {
            environment.put("JR_INTEGRATION_SCRIPT", integrationScript.replace('\\', '/'));
         }

         if (!isBlank(folderToEnter)) {
            environment.put("JR_TASK_DIR", folderToEnter.replace('\\', '/'));
         }
      }
   }

   public static boolean hidesShellScriptRun(boolean windows, boolean ourProject, boolean standard) {
      return windows && ourProject && standard;
   }

   public static ShellTerminal.GitBashNotice notice(ShellTerminal.Choice choice, boolean told, boolean withdrawn, BooleanSupplier muted) {
      if (choice == ShellTerminal.Choice.NO_GIT_BASH) {
         return !told && !muted.getAsBoolean() ? ShellTerminal.GitBashNotice.SHOW : ShellTerminal.GitBashNotice.NONE;
      } else if (choice != ShellTerminal.Choice.REPLACE && choice != ShellTerminal.Choice.INTEGRATE) {
         return ShellTerminal.GitBashNotice.NONE;
      } else {
         return (!told || withdrawn) && !muted.getAsBoolean() ? ShellTerminal.GitBashNotice.NONE : ShellTerminal.GitBashNotice.WITHDRAW;
      }
   }

   private static boolean isBlank(String value) {
      return value == null || value.isBlank();
   }

   private static String comparable(String path) {
      return trimSlashes(path.replace('\\', '/')).toLowerCase(Locale.ROOT);
   }

   private static void addUnder(List<String> candidates, String base, String relative) {
      if (base != null) {
         String folder = unquote(base.trim());
         if (isAbsoluteWindowsPath(folder)) {
            candidates.add(join(trimSeparators(folder.replace('/', '\\')), relative));
         }
      }
   }

   private static boolean acceptable(String candidate) {
      String lower = candidate.toLowerCase(Locale.ROOT);
      return lower.endsWith("\\bin\\bash.exe")
         && !lower.endsWith("\\usr\\bin\\bash.exe")
         && !lower.contains("\\system32\\")
         && !lower.contains("\\syswow64\\")
         && !lower.contains("\\sysnative\\");
   }

   private static boolean isAbsoluteWindowsPath(String path) {
      return path.length() < 3 || !Character.isLetter(path.charAt(0)) || path.charAt(1) != ':' || path.charAt(2) != '\\' && path.charAt(2) != '/'
         ? path.startsWith("\\\\") && path.length() > 2
         : true;
   }

   private static String unquote(String value) {
      return value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"") ? value.substring(1, value.length() - 1) : value;
   }

   private static String trimSeparators(String path) {
      String result = path;

      while (result.length() > 3 && result.endsWith("\\")) {
         result = result.substring(0, result.length() - 1);
      }

      return result;
   }

   private static String join(String folder, String relative) {
      return folder.endsWith("\\") ? folder + relative : folder + "\\" + relative;
   }

   private static String trimSlashes(String path) {
      String result = path;

      while (result.length() > 1 && result.endsWith("/")) {
         result = result.substring(0, result.length() - 1);
      }

      return result;
   }

   private static String parent(String path) {
      int slash = path.lastIndexOf(92);
      return slash <= 2 ? null : path.substring(0, slash);
   }

   private static String fileName(String path) {
      int slash = Math.max(path.lastIndexOf(47), path.lastIndexOf(92));
      return slash >= 0 ? path.substring(slash + 1) : path;
   }

   public static boolean appendsCourseTools(ShellTerminal.Choice choice) {
      return choice == ShellTerminal.Choice.REPLACE || choice == ShellTerminal.Choice.INTEGRATE;
   }

   public static ShellTerminal.Choice expectedTab(boolean windows, boolean ourProject, boolean standard, ShellTerminal.Choice lastTab, Supplier<String> gitBash) {
      return !windows
            || !ourProject
            || !standard
            || lastTab != ShellTerminal.Choice.INTEGRATE && lastTab != ShellTerminal.Choice.NOT_DEFAULT_SHELL && lastTab != ShellTerminal.Choice.GEN1_BLOCKS
         ? decideForDefaultShell(windows, ourProject, standard, gitBash)
         : lastTab;
   }

   public static boolean aboutCourseTab(ShellTerminal.Choice choice) {
      return choice != null
         && choice != ShellTerminal.Choice.NOT_WINDOWS
         && choice != ShellTerminal.Choice.NOT_OUR_PROJECT
         && choice != ShellTerminal.Choice.STANDARD_OFF;
   }

   public enum Choice {
      REPLACE,
      INTEGRATE,
      NOT_WINDOWS,
      NOT_OUR_PROJECT,
      STANDARD_OFF,
      NOT_DEFAULT_SHELL,
      GEN1_BLOCKS,
      NO_GIT_BASH;
   }

   public static final class GitBashLookup {
      public static final long PATH_RETRY_MILLIS = 60000L;
      private final Function<String, String> environment;
      private final Predicate<String> isFile;
      private final LongSupplier clock;
      private String found;
      private boolean pathSearched;
      private long pathSearchedAt;

      public GitBashLookup(Function<String, String> environment, Predicate<String> isFile, LongSupplier clock) {
         this.environment = environment;
         this.isFile = isFile;
         this.clock = clock;
      }

      public synchronized String find() {
         if (this.found != null && this.isFile.test(this.found)) {
            return this.found;
         }

         this.found = ShellTerminal.findFixedGitBash(this.environment, this.isFile);
         if (this.found == null) {
            long now = this.clock.getAsLong();
            if (!this.pathSearched || now - this.pathSearchedAt >= 60000L) {
               this.pathSearched = true;
               this.pathSearchedAt = now;
               this.found = ShellTerminal.findGitBashInPath(this.environment, this.isFile);
            }
         }

         return this.found;
      }
   }

   public enum GitBashNotice {
      SHOW,
      WITHDRAW,
      NONE;
   }

   public static final class PlusFolder {
      public static final ShellTerminal.PlusFolder ROOT = new ShellTerminal.PlusFolder(null);
      public static final ShellTerminal.PlusFolder NONE = new ShellTerminal.PlusFolder(null);
      private final String folder;

      private PlusFolder(String folder) {
         this.folder = folder;
      }

      public static ShellTerminal.PlusFolder of(String folder) {
         return ShellTerminal.isBlank(folder) ? ROOT : new ShellTerminal.PlusFolder(folder);
      }

      public String folder() {
         return this.folder;
      }
   }

   public record PosixTab(ShellTerminal.Shell shell, String integrationScript, boolean login) {
   }

   public enum Shell {
      BASH,
      ZSH,
      OTHER;
   }

   public enum Standard {
      NONE,
      TERMINAL,
      SHELL_COURSE;

      public boolean applies() {
         return this != NONE;
      }
   }

   public record StartDirectory(String own, String defaultFolder) {
   }
}
