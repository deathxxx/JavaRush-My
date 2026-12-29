package com.homework.plugin.task;

import com.homework.plugin.service.PluginPlatform;
import com.homework.plugin.service.lang.SolutionFileFilter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public record TaskProfile(
   String family,
   String profession,
   TaskProfile.Structure structure,
   TaskProfile.Buttons buttons,
   TaskProfile.Run run,
   TaskProfile.EntryPoint entryPoint,
   List<String> openOnSelect,
   List<TaskKind> kinds,
   SolutionFileFilter.Profile submitSet,
   ShellTerminal.Standard terminal,
   TaskProfile.Environment environment,
   List<TaskProfile.ToolNeed> tools,
   TaskProfile.GitRoot gitRoot,
   String sizeLimitText,
   Set<TaskProfile.Field> behindShellSwitch
) {
   public static final String SIZE_LIMIT_TEXT = "validation.error.big.size";
   private static final Pattern FAMILY = Pattern.compile("[a-z][a-z0-9]*");
   private static final Pattern PROFESSION = Pattern.compile("[A-Z][A-Z0-9_]*");

   public TaskProfile(
      String family,
      String profession,
      TaskProfile.Structure structure,
      TaskProfile.Buttons buttons,
      TaskProfile.Run run,
      TaskProfile.EntryPoint entryPoint,
      List<String> openOnSelect,
      List<TaskKind> kinds,
      SolutionFileFilter.Profile submitSet,
      ShellTerminal.Standard terminal,
      TaskProfile.Environment environment,
      List<TaskProfile.ToolNeed> tools,
      TaskProfile.GitRoot gitRoot,
      String sizeLimitText,
      Set<TaskProfile.Field> behindShellSwitch
   ) {
      Objects.requireNonNull(family, "family");
      if (family.isEmpty() != (profession == null)) {
         throw new IllegalArgumentException("у LEGACY нет ни семейства, ни курса, у строки курса есть оба: " + family + " / " + profession);
      }

      if (!family.isEmpty() && !FAMILY.matcher(family).matches()) {
         throw new IllegalArgumentException("семейство — сегмент ключа без точек, строчными: " + family);
      }

      if (profession != null && !PROFESSION.matcher(profession).matches()) {
         throw new IllegalArgumentException("курс — строкой сервера: " + profession);
      }

      Objects.requireNonNull(structure, "structure");
      Objects.requireNonNull(buttons, "buttons");
      Objects.requireNonNull(run, "run");
      Objects.requireNonNull(entryPoint, "entryPoint");
      openOnSelect = List.copyOf(openOnSelect);
      kinds = List.copyOf(kinds);
      Objects.requireNonNull(submitSet, "submitSet");
      Objects.requireNonNull(terminal, "terminal");
      Objects.requireNonNull(environment, "environment");
      tools = List.copyOf(tools);
      Objects.requireNonNull(gitRoot, "gitRoot");
      if (sizeLimitText != null && !sizeLimitText.isBlank()) {
         behindShellSwitch = Set.copyOf(behindShellSwitch);
         if (!behindShellSwitch.contains(TaskProfile.Field.STRUCTURE) && !behindShellSwitch.contains(TaskProfile.Field.ENVIRONMENT)) {
            this.family = family;
            this.profession = profession;
            this.structure = structure;
            this.buttons = buttons;
            this.run = run;
            this.entryPoint = entryPoint;
            this.openOnSelect = openOnSelect;
            this.kinds = kinds;
            this.submitSet = submitSet;
            this.terminal = terminal;
            this.environment = environment;
            this.tools = tools;
            this.gitRoot = gitRoot;
            this.sizeLimitText = sizeLimitText;
            this.behindShellSwitch = behindShellSwitch;
         } else {
            throw new IllegalArgumentException("выключатель курсов-оболочек не гасит структуру и среду: " + family);
         }
      } else {
         throw new IllegalArgumentException("текст «решение слишком велико» — ключ словаря: " + family);
      }
   }

   public TaskProfile(
      String family,
      String profession,
      TaskProfile.Structure structure,
      TaskProfile.Buttons buttons,
      TaskProfile.Run run,
      TaskProfile.EntryPoint entryPoint,
      List<String> openOnSelect,
      List<TaskKind> kinds,
      SolutionFileFilter.Profile submitSet,
      ShellTerminal.Standard terminal,
      TaskProfile.Environment environment,
      List<TaskProfile.ToolNeed> tools,
      Set<TaskProfile.Field> behindShellSwitch
   ) {
      this(
         family,
         profession,
         structure,
         buttons,
         run,
         entryPoint,
         openOnSelect,
         kinds,
         submitSet,
         terminal,
         environment,
         tools,
         TaskProfile.GitRoot.NONE,
         behindShellSwitch
      );
   }

   public TaskProfile(
      String family,
      String profession,
      TaskProfile.Structure structure,
      TaskProfile.Buttons buttons,
      TaskProfile.Run run,
      TaskProfile.EntryPoint entryPoint,
      List<String> openOnSelect,
      List<TaskKind> kinds,
      SolutionFileFilter.Profile submitSet,
      ShellTerminal.Standard terminal,
      TaskProfile.Environment environment,
      List<TaskProfile.ToolNeed> tools,
      TaskProfile.GitRoot gitRoot,
      Set<TaskProfile.Field> behindShellSwitch
   ) {
      this(
         family,
         profession,
         structure,
         buttons,
         run,
         entryPoint,
         openOnSelect,
         kinds,
         submitSet,
         terminal,
         environment,
         tools,
         gitRoot,
         "validation.error.big.size",
         behindShellSwitch
      );
   }

   public boolean isLegacy() {
      return this.family.isEmpty();
   }

   public boolean runButtonPossible() {
      return this.run.kind() != TaskProfile.RunKind.NONE;
   }

   public boolean runButtonPossible(TaskKind kind) {
      return TaskProfiles.runOf(this, kind).kind() != TaskProfile.RunKind.NONE;
   }

   public boolean offersSourceFile() {
      return this.isLegacy() || this.environment == TaskProfile.Environment.JDK || this.environment == TaskProfile.Environment.PYTHON;
   }

   public boolean runButtonDependsOnKind() {
      for (TaskKind kind : this.kinds) {
         if (kind.run() != null && this.runButtonPossible(kind) != this.runButtonPossible()) {
            return true;
         }
      }

      return false;
   }

   TaskProfile withFieldsOf(TaskProfile from, Set<TaskProfile.Field> fields) {
      return new TaskProfile(
         this.family,
         this.profession,
         fields.contains(TaskProfile.Field.STRUCTURE) ? from.structure : this.structure,
         fields.contains(TaskProfile.Field.BUTTONS) ? from.buttons : this.buttons,
         fields.contains(TaskProfile.Field.RUN) ? from.run : this.run,
         fields.contains(TaskProfile.Field.ENTRY_POINT) ? from.entryPoint : this.entryPoint,
         fields.contains(TaskProfile.Field.OPEN_ON_SELECT) ? from.openOnSelect : this.openOnSelect,
         fields.contains(TaskProfile.Field.KINDS) ? from.kinds : this.kinds,
         fields.contains(TaskProfile.Field.SUBMIT_SET) ? from.submitSet : this.submitSet,
         fields.contains(TaskProfile.Field.TERMINAL) ? from.terminal : this.terminal,
         fields.contains(TaskProfile.Field.ENVIRONMENT) ? from.environment : this.environment,
         fields.contains(TaskProfile.Field.TOOLS) ? from.tools : this.tools,
         fields.contains(TaskProfile.Field.GIT_ROOT) ? from.gitRoot : this.gitRoot,
         this.sizeLimitText,
         this.behindShellSwitch
      );
   }

   public record Buttons(TaskProfile.Visibility debug, TaskProfile.Visibility styleCheck) {
      public static final TaskProfile.Buttons CODE = new TaskProfile.Buttons(TaskProfile.Visibility.CODE, TaskProfile.Visibility.CODE);
      public static final TaskProfile.Buttons ALLOWED = new TaskProfile.Buttons(TaskProfile.Visibility.ALLOWED, TaskProfile.Visibility.ALLOWED);
      public static final TaskProfile.Buttons HIDDEN = new TaskProfile.Buttons(TaskProfile.Visibility.HIDDEN, TaskProfile.Visibility.HIDDEN);

      public Buttons {
         Objects.requireNonNull(debug, "debug");
         Objects.requireNonNull(styleCheck, "styleCheck");
      }
   }

   public enum Delivery {
      OFFER,
      HINT,
      NEVER;
   }

   public enum EntryPoint {
      MAIN_CLASS("main-class"),
      KOTLIN_MAIN("kotlin-main"),
      PY_FILE("py-file"),
      SQL_FILE("sql-file"),
      COURSE_COMMAND("course-command"),
      NONE("none"),
      CODE(null);

      private final String profileValue;

      EntryPoint(String profileValue) {
         this.profileValue = profileValue;
      }

      public String profileValue() {
         return this.profileValue;
      }

      public static Optional<TaskProfile.EntryPoint> fromProfile(String value) {
         for (TaskProfile.EntryPoint entry : values()) {
            if (entry.profileValue != null && entry.profileValue.equals(value)) {
               return Optional.of(entry);
            }
         }

         return Optional.empty();
      }
   }

   public enum Environment {
      JDK("jdk"),
      PYTHON("python"),
      NODE("node"),
      PHP("php"),
      NONE("none");

      private final String profileValue;

      Environment(String profileValue) {
         this.profileValue = profileValue;
      }

      public String profileValue() {
         return this.profileValue;
      }

      public static Optional<TaskProfile.Environment> fromProfile(String value) {
         for (TaskProfile.Environment environment : values()) {
            if (environment.profileValue.equals(value)) {
               return Optional.of(environment);
            }
         }

         return Optional.empty();
      }
   }

   public enum Field {
      STRUCTURE,
      BUTTONS,
      RUN,
      ENTRY_POINT,
      OPEN_ON_SELECT,
      KINDS,
      SUBMIT_SET,
      TERMINAL,
      ENVIRONMENT,
      TOOLS,
      GIT_ROOT;
   }

   public enum GitRoot {
      NONE,
      TASK_FOLDER;
   }

   public record Run(TaskProfile.RunKind kind, String command, List<String> before, TaskProfile.WorkDir workDir, Set<PluginPlatform> ides) {
      public static final TaskProfile.Run CODE = new TaskProfile.Run(TaskProfile.RunKind.CODE, null, List.of(), TaskProfile.WorkDir.CODE, Set.of());
      public static final TaskProfile.Run NONE = new TaskProfile.Run(TaskProfile.RunKind.NONE, null, List.of(), TaskProfile.WorkDir.TASK_FOLDER, Set.of());

      public Run {
         Objects.requireNonNull(kind, "kind");
         Objects.requireNonNull(workDir, "workDir");
         before = List.copyOf(before);
         ides = Set.copyOf(ides);
         boolean courseCommand = kind == TaskProfile.RunKind.COURSE_COMMAND;
         if (courseCommand != (command != null && !command.isBlank())) {
            throw new IllegalArgumentException("команда — у вида course-command и только у него: " + kind + " / " + command);
         }

         if (!courseCommand && !before.isEmpty()) {
            throw new IllegalArgumentException("шаги до запуска — только у команды курса: " + kind);
         }

         boolean byLanguageModule = kind == TaskProfile.RunKind.IDE || kind == TaskProfile.RunKind.GRADLE;
         if (byLanguageModule == ides.isEmpty()) {
            throw new IllegalArgumentException("IDE запуска — у видов ide и gradle, и только у них: " + kind + " / " + ides);
         }
      }

      public static TaskProfile.Run ide(TaskProfile.WorkDir workDir, PluginPlatform... ides) {
         return new TaskProfile.Run(TaskProfile.RunKind.IDE, null, List.of(), workDir, Set.of(ides));
      }

      public static TaskProfile.Run gradle(TaskProfile.WorkDir workDir, PluginPlatform... ides) {
         return new TaskProfile.Run(TaskProfile.RunKind.GRADLE, null, List.of(), workDir, Set.of(ides));
      }
   }

   public enum RunKind {
      IDE("ide"),
      GRADLE("gradle"),
      COURSE_COMMAND("course-command"),
      PSQL("psql"),
      SERVER("server-only"),
      NONE(null),
      CODE(null);

      private final String profileValue;

      RunKind(String profileValue) {
         this.profileValue = profileValue;
      }

      public String profileValue() {
         return this.profileValue;
      }

      public static Optional<TaskProfile.RunKind> fromProfile(String value) {
         if (value == null) {
            return Optional.of(NONE);
         }

         for (TaskProfile.RunKind kind : values()) {
            if (value.equals(kind.profileValue)) {
               return Optional.of(kind);
            }
         }

         return Optional.empty();
      }
   }

   public enum Structure {
      CODE,
      COURSE_2026;
   }

   public enum Tool {
      GIT("git"),
      NODE("node"),
      KUBECTL("kubectl"),
      KIND("kind"),
      DOCKER("docker"),
      POSTGRESQL("postgresql"),
      DATAGRIP("datagrip"),
      PLAYWRIGHT("playwright"),
      EXCEL("excel"),
      PHP("php"),
      COMPOSER("composer");

      private final String profileValue;

      Tool(String profileValue) {
         this.profileValue = profileValue;
      }

      public String profileValue() {
         return this.profileValue;
      }

      public static Optional<TaskProfile.Tool> fromProfile(String value) {
         for (TaskProfile.Tool tool : values()) {
            if (tool.profileValue.equals(value)) {
               return Optional.of(tool);
            }
         }

         return Optional.empty();
      }
   }

   public record ToolNeed(
      TaskProfile.Tool tool, TaskProfile.When when, TaskProfile.Delivery delivery, String lecture, List<String> minVersions, String courseVersion
   ) {
      public ToolNeed {
         Objects.requireNonNull(tool, "tool");
         Objects.requireNonNull(when, "when");
         Objects.requireNonNull(delivery, "delivery");
         minVersions = List.copyOf(minVersions);
      }

      public ToolNeed(TaskProfile.Tool tool, TaskProfile.When when, TaskProfile.Delivery delivery, String lecture) {
         this(tool, when, delivery, lecture, List.of(), null);
      }

      public boolean versioned() {
         return !this.minVersions.isEmpty() || this.courseVersion != null;
      }
   }

   public enum Visibility {
      ALLOWED,
      HIDDEN,
      CODE;

      public boolean hides() {
         return this == HIDDEN;
      }
   }

   public enum When {
      MODULE_1,
      ON_RUN;
   }

   public enum WorkDir {
      TASK_FOLDER,
      ENTRY_FOLDER,
      PROJECT,
      CODE;
   }
}
