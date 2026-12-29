package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CourseTools {
   private static final Pattern LECTURE = Pattern.compile("(\\d+)\\.(\\d+)");

   private CourseTools() {
   }

   public static List<TaskProfile.ToolNeed> toCheck(List<TaskProfile.ToolNeed> tools, TaskProfile.When when, ToolLookup.Os os) {
      List<TaskProfile.ToolNeed> checked = new ArrayList<>();

      for (TaskProfile.ToolNeed need : tools) {
         if ((when == null || need.when() == when) && checkedOn(need.tool(), os)) {
            checked.add(need);
         }
      }

      return checked;
   }

   static boolean checkedOn(TaskProfile.Tool tool, ToolLookup.Os os) {
      if (program(tool) == null) {
         return false;
      }

      return switch (tool) {
         case GIT -> os != ToolLookup.Os.WINDOWS;
         case KIND, KUBECTL -> os == ToolLookup.Os.LINUX;
         default -> true;
      };
   }

   public static String program(TaskProfile.Tool tool) {
      return switch (tool) {
         case GIT -> "git";
         case KIND -> "kind";
         case KUBECTL -> "kubectl";
         case NODE -> "node";
         case DOCKER -> "docker";
         case POSTGRESQL -> "psql";
         case PHP -> "php";
         case COMPOSER -> "composer";
         case PLAYWRIGHT, DATAGRIP, EXCEL -> null;
      };
   }

   public static TaskProfile.Tool toolOf(String program) {
      if (program != null && !program.isBlank()) {
         return switch (CourseCommands.programName(program)) {
            case "node", "npm", "npx", "tsc" -> TaskProfile.Tool.NODE;
            case "psql" -> TaskProfile.Tool.POSTGRESQL;
            case "git" -> TaskProfile.Tool.GIT;
            case "docker" -> TaskProfile.Tool.DOCKER;
            case "kubectl" -> TaskProfile.Tool.KUBECTL;
            case "kind" -> TaskProfile.Tool.KIND;
            case "php" -> TaskProfile.Tool.PHP;
            case "composer" -> TaskProfile.Tool.COMPOSER;
            default -> null;
         };
      } else {
         return null;
      }
   }

   public static List<TaskProfile.ToolNeed> missingAtRun(List<TaskProfile.ToolNeed> rowTools, Collection<String> missingPrograms, ToolLookup.Os os) {
      List<TaskProfile.Tool> missing = new ArrayList<>();

      for (String program : missingPrograms) {
         TaskProfile.Tool tool = toolOf(program);
         if (tool != null) {
            missing.add(tool);
         }
      }

      List<TaskProfile.ToolNeed> needs = new ArrayList<>();

      for (TaskProfile.ToolNeed need : toCheck(rowTools, null, os)) {
         if (missing.contains(need.tool())) {
            needs.add(need);
         }
      }

      return needs;
   }

   public static List<String> terminalPrograms(List<TaskProfile.ToolNeed> courseTools, List<TaskProfile.ToolNeed> taskTools, ToolLookup.Os os) {
      Set<String> programs = new LinkedHashSet<>();

      for (List<TaskProfile.ToolNeed> tools : List.of(courseTools, taskTools)) {
         for (TaskProfile.ToolNeed need : toCheck(tools, null, os)) {
            programs.add(program(need.tool()));
         }
      }

      return List.copyOf(programs);
   }

   public static String missingText(String lectureTemplate, String installerTemplate, String tail, List<TaskProfile.ToolNeed> list) {
      List<String> lines = new ArrayList<>();

      for (TaskProfile.ToolNeed need : list) {
         String name = displayName(need.tool());
         int[] lecture = lecture(need.lecture());
         lines.add(lecture != null ? String.format(lectureTemplate, name, lecture[0], lecture[1]) : String.format(installerTemplate, name));
      }

      lines.add(tail);
      return String.join("\n", lines);
   }

   public static String title(String one, String many, List<TaskProfile.Tool> tools) {
      if (tools.size() == 1) {
         return String.format(one, displayName(tools.get(0)));
      }

      List<String> names = new ArrayList<>();

      for (TaskProfile.Tool tool : tools) {
         names.add(displayName(tool));
      }

      return String.format(many, String.join(", ", names));
   }

   public static CourseTools.Step notice(
      List<TaskProfile.ToolNeed> rowTools,
      Collection<TaskProfile.Tool> checked,
      Collection<TaskProfile.Tool> missing,
      Collection<TaskProfile.Tool> onScreen,
      Collection<TaskProfile.Tool> told,
      Predicate<TaskProfile.Tool> muted,
      boolean asked
   ) {
      List<TaskProfile.ToolNeed> list = new ArrayList<>();
      Set<TaskProfile.Tool> seen = new LinkedHashSet<>();

      for (TaskProfile.ToolNeed need : rowTools) {
         TaskProfile.Tool tool = need.tool();
         if (seen.add(tool)) {
            boolean stays = checked.contains(tool) ? missing.contains(tool) && !muted.test(tool) : onScreen.contains(tool);
            if (stays) {
               list.add(need);
            }
         }
      }

      if (list.isEmpty()) {
         return new CourseTools.Step(onScreen.isEmpty() ? CourseTools.Notice.NONE : CourseTools.Notice.WITHDRAW, List.of());
      }

      boolean news = list.stream().anyMatch(needx -> !told.contains(needx.tool()));
      return new CourseTools.Step(!news && !asked ? CourseTools.Notice.NONE : CourseTools.Notice.SHOW, !news && !asked ? List.of() : list);
   }

   public static List<CourseTools.Button> buttons(List<TaskProfile.ToolNeed> list, Predicate<TaskProfile.Tool> downloader) {
      List<CourseTools.Button> buttons = new ArrayList<>();
      if (list.stream().anyMatch(need -> need.delivery() == TaskProfile.Delivery.OFFER && downloader.test(need.tool()))) {
         buttons.add(CourseTools.Button.DOWNLOAD);
      }

      buttons.add(CourseTools.Button.RECHECK);
      buttons.add(CourseTools.Button.HOW_TO);
      buttons.add(CourseTools.Button.MUTE);
      return buttons;
   }

   public static List<String> installPages(List<TaskProfile.ToolNeed> list) {
      Set<String> pages = new LinkedHashSet<>();

      for (TaskProfile.ToolNeed need : list) {
         pages.add(installPage(need.tool()));
      }

      return List.copyOf(pages);
   }

   public static CourseTools.Found found(ToolLookup.Os os, ShellTerminal.Choice nextTab, boolean tabProgram, boolean inPath) {
      if (inPath) {
         return CourseTools.Found.IN_PATH;
      } else if (os != ToolLookup.Os.WINDOWS) {
         return CourseTools.Found.SHELL_PROFILE;
      } else {
         return ShellTerminal.appendsCourseTools(nextTab) && tabProgram ? CourseTools.Found.NEW_TAB : CourseTools.Found.RESTART_IDE;
      }
   }

   public static String foundText(Function<CourseTools.Found, String> templates, List<CourseTools.FoundProgram> found) {
      List<String> lines = new ArrayList<>();

      for (CourseTools.FoundProgram program : found) {
         lines.add(String.format(templates.apply(program.kind()), displayName(program.tool()), program.folder()));
      }

      return String.join("\n", lines);
   }

   public static int[] lecture(String manualSetup) {
      if (manualSetup == null) {
         return null;
      }

      Matcher matcher = LECTURE.matcher(manualSetup.trim());
      if (!matcher.matches()) {
         return null;
      }

      try {
         return new int[]{Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2))};
      } catch (NumberFormatException tooLong) {
         return null;
      }
   }

   public static String displayName(TaskProfile.Tool tool) {
      return switch (tool) {
         case GIT -> "Git";
         case KIND -> "kind";
         case KUBECTL -> "kubectl";
         case NODE -> "Node.js";
         case DOCKER -> "Docker";
         case POSTGRESQL -> "PostgreSQL";
         case PHP -> "PHP";
         case COMPOSER -> "Composer";
         case PLAYWRIGHT -> "Playwright";
         case DATAGRIP -> "DataGrip";
         case EXCEL -> "Excel";
      };
   }

   public static String installPage(TaskProfile.Tool tool) {
      return switch (tool) {
         case GIT -> "https://git-scm.com/downloads";
         case KIND -> "https://kind.sigs.k8s.io/docs/user/quick-start/#installation";
         case KUBECTL -> "https://kubernetes.io/docs/tasks/tools/";
         case NODE -> "https://nodejs.org/en/download";
         case DOCKER -> "https://docs.docker.com/get-started/get-docker/";
         case POSTGRESQL -> "https://www.postgresql.org/download/";
         case PHP -> "https://www.php.net/downloads.php";
         case COMPOSER -> "https://getcomposer.org/download/";
         case PLAYWRIGHT -> "https://playwright.dev/docs/intro";
         case DATAGRIP -> "https://www.jetbrains.com/datagrip/download/";
         case EXCEL -> "https://www.microsoft.com/microsoft-365/excel";
      };
   }

   public static boolean tellsMissingTool(String stepProgram, Predicate<String> isFound) {
      TaskProfile.Tool tool = toolOf(stepProgram);
      String program = tool == null ? null : program(tool);
      return program == null ? false : program.equals(CourseCommands.programName(stepProgram)) || !isFound.test(program);
   }

   public enum Button {
      DOWNLOAD,
      RECHECK,
      HOW_TO,
      MUTE;
   }

   public enum Found {
      IN_PATH,
      NEW_TAB,
      RESTART_IDE,
      SHELL_PROFILE;
   }

   public record FoundProgram(TaskProfile.Tool tool, String folder, CourseTools.Found kind) {
   }

   public enum Notice {
      SHOW,
      WITHDRAW,
      NONE;
   }

   public record Step(CourseTools.Notice notice, List<TaskProfile.ToolNeed> list) {
      public Step {
         list = List.copyOf(list);
      }
   }
}
