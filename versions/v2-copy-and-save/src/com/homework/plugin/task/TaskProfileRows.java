package com.homework.plugin.task;

import com.homework.plugin.service.PluginPlatform;
import com.homework.plugin.service.lang.SolutionFileFilter;
import java.util.List;
import java.util.Set;

public final class TaskProfileRows {
   static final Set<TaskProfile.Field> SHELL_SWITCH = Set.of(
      TaskProfile.Field.BUTTONS,
      TaskProfile.Field.RUN,
      TaskProfile.Field.ENTRY_POINT,
      TaskProfile.Field.KINDS,
      TaskProfile.Field.SUBMIT_SET,
      TaskProfile.Field.TERMINAL,
      TaskProfile.Field.TOOLS
   );
   static final Set<TaskProfile.Field> QA_SWITCH = Set.of(
      TaskProfile.Field.BUTTONS,
      TaskProfile.Field.RUN,
      TaskProfile.Field.ENTRY_POINT,
      TaskProfile.Field.OPEN_ON_SELECT,
      TaskProfile.Field.KINDS,
      TaskProfile.Field.SUBMIT_SET,
      TaskProfile.Field.TERMINAL,
      TaskProfile.Field.TOOLS,
      TaskProfile.Field.GIT_ROOT
   );
   public static final TaskProfile LEGACY = new TaskProfile(
      "",
      null,
      TaskProfile.Structure.CODE,
      TaskProfile.Buttons.CODE,
      TaskProfile.Run.CODE,
      TaskProfile.EntryPoint.CODE,
      List.of(),
      List.of(),
      SolutionFileFilter.Profile.DEFAULT,
      ShellTerminal.Standard.NONE,
      TaskProfile.Environment.JDK,
      List.of(),
      Set.of()
   );
   public static final TaskProfile PYTHON_2026 = new TaskProfile(
      "python2026",
      "PYTHON_2026",
      TaskProfile.Structure.COURSE_2026,
      TaskProfile.Buttons.ALLOWED,
      TaskProfile.Run.ide(TaskProfile.WorkDir.ENTRY_FOLDER, PluginPlatform.PYCHARM),
      TaskProfile.EntryPoint.PY_FILE,
      List.of(),
      List.of(TaskKind.of("python", null), TaskKind.of("python-project", "pyproject.toml")),
      SolutionFileFilter.Profile.PYTHON_2026,
      ShellTerminal.Standard.NONE,
      TaskProfile.Environment.PYTHON,
      List.of(),
      Set.of()
   );
   public static final TaskProfile JAVA_2026 = new TaskProfile(
      "java2026",
      "JAVA_2026",
      TaskProfile.Structure.COURSE_2026,
      TaskProfile.Buttons.ALLOWED,
      TaskProfile.Run.ide(TaskProfile.WorkDir.TASK_FOLDER, PluginPlatform.INTELLIJ),
      TaskProfile.EntryPoint.MAIN_CLASS,
      List.of(),
      List.of(
         TaskKind.of("java", null),
         new TaskKind(
            "gradle",
            "build.gradle.kts",
            null,
            TaskProfile.Run.gradle(TaskProfile.WorkDir.TASK_FOLDER, PluginPlatform.INTELLIJ),
            TaskProfile.EntryPoint.COURSE_COMMAND
         ),
         new TaskKind(
            "gradle-groovy",
            "build.gradle",
            null,
            TaskProfile.Run.gradle(TaskProfile.WorkDir.TASK_FOLDER, PluginPlatform.INTELLIJ),
            TaskProfile.EntryPoint.COURSE_COMMAND
         )
      ),
      SolutionFileFilter.Profile.JAVA_2026,
      ShellTerminal.Standard.NONE,
      TaskProfile.Environment.JDK,
      List.of(),
      Set.of()
   );
   public static final TaskProfile GIT_2026 = shellCourse(
      "git2026",
      "GIT_2026",
      List.of(TaskKind.of("shell", "solution.sh")),
      List.of(
         new TaskProfile.ToolNeed(TaskProfile.Tool.GIT, TaskProfile.When.MODULE_1, TaskProfile.Delivery.HINT, "3.1"),
         new TaskProfile.ToolNeed(TaskProfile.Tool.NODE, TaskProfile.When.MODULE_1, TaskProfile.Delivery.HINT, "4.1")
      )
   );
   public static final TaskProfile DOCKER_2026 = shellCourse(
      "docker2026",
      "DOCKER_2026",
      List.of(
         TaskKind.of("shell", "solution.sh"),
         TaskKind.of("compose", "compose.yaml"),
         TaskKind.of("image", "Dockerfile"),
         TaskKind.of("node-in-image", "package.json")
      ),
      List.of(new TaskProfile.ToolNeed(TaskProfile.Tool.DOCKER, TaskProfile.When.MODULE_1, TaskProfile.Delivery.NEVER, "2.3"))
   );
   public static final TaskProfile KUBERNETES_2026 = shellCourse(
      "kubernetes2026",
      "KUBERNETES_2026",
      List.of(TaskKind.of("shell", "solution.sh")),
      List.of(
         new TaskProfile.ToolNeed(TaskProfile.Tool.DOCKER, TaskProfile.When.MODULE_1, TaskProfile.Delivery.NEVER, "2.3"),
         new TaskProfile.ToolNeed(TaskProfile.Tool.KUBECTL, TaskProfile.When.MODULE_1, TaskProfile.Delivery.HINT, null),
         new TaskProfile.ToolNeed(TaskProfile.Tool.KIND, TaskProfile.When.MODULE_1, TaskProfile.Delivery.HINT, null)
      )
   );
   public static final TaskProfile QA_2026 = new TaskProfile(
      "qa2026",
      "QA_2026",
      TaskProfile.Structure.CODE,
      TaskProfile.Buttons.HIDDEN,
      TaskProfile.Run.NONE,
      TaskProfile.EntryPoint.NONE,
      List.of("README.md"),
      List.of(
         new TaskKind("text", null, null, null, TaskProfile.EntryPoint.NONE),
         new TaskKind(
            "playwright",
            "package.json",
            null,
            new TaskProfile.Run(TaskProfile.RunKind.COURSE_COMMAND, "npx playwright test", List.of(), TaskProfile.WorkDir.TASK_FOLDER, Set.of()),
            TaskProfile.EntryPoint.COURSE_COMMAND
         )
      ),
      SolutionFileFilter.Profile.QA_2026,
      ShellTerminal.Standard.TERMINAL,
      TaskProfile.Environment.NONE,
      List.of(new TaskProfile.ToolNeed(TaskProfile.Tool.NODE, TaskProfile.When.ON_RUN, TaskProfile.Delivery.HINT, "24.5")),
      TaskProfile.GitRoot.TASK_FOLDER,
      QA_SWITCH
   );
   public static final TaskProfile SQL_2026 = new TaskProfile(
      "sql2026",
      "SQL_2026",
      TaskProfile.Structure.CODE,
      TaskProfile.Buttons.HIDDEN,
      new TaskProfile.Run(TaskProfile.RunKind.PSQL, null, List.of(), TaskProfile.WorkDir.TASK_FOLDER, Set.of()),
      TaskProfile.EntryPoint.SQL_FILE,
      List.of("solution.sql"),
      List.of(),
      SolutionFileFilter.Profile.DEFAULT,
      ShellTerminal.Standard.NONE,
      TaskProfile.Environment.NONE,
      List.of(new TaskProfile.ToolNeed(TaskProfile.Tool.POSTGRESQL, TaskProfile.When.ON_RUN, TaskProfile.Delivery.NEVER, "4.2")),
      Set.of()
   );
   public static final TaskProfile TYPESCRIPT_2026 = new TaskProfile(
      "typescript2026",
      "TYPESCRIPT_2026",
      TaskProfile.Structure.CODE,
      TaskProfile.Buttons.HIDDEN,
      new TaskProfile.Run(TaskProfile.RunKind.COURSE_COMMAND, "npm start", List.of("tsc --noEmit"), TaskProfile.WorkDir.TASK_FOLDER, Set.of()),
      TaskProfile.EntryPoint.COURSE_COMMAND,
      List.of("main.ts", "src/main.ts", "catalog/main.ts"),
      List.of(),
      SolutionFileFilter.Profile.TYPESCRIPT_2026,
      ShellTerminal.Standard.TERMINAL,
      TaskProfile.Environment.NODE,
      List.of(new TaskProfile.ToolNeed(TaskProfile.Tool.NODE, TaskProfile.When.ON_RUN, TaskProfile.Delivery.HINT, "5.2", List.of("22.18", "23.6"), "26")),
      Set.of()
   );
   public static final String SIZE_LIMIT_TEXT_WORKBOOK = "validation.error.big.size.workbook";
   public static final TaskProfile DATA_ANALYTICS_2026 = new TaskProfile(
      "dataanalytics2026",
      "DATA_ANALYTICS_2026",
      TaskProfile.Structure.CODE,
      TaskProfile.Buttons.HIDDEN,
      TaskProfile.Run.NONE,
      TaskProfile.EntryPoint.NONE,
      List.of("answer.txt"),
      List.of(TaskKind.of("workbook", null)),
      SolutionFileFilter.Profile.DATA_ANALYTICS_2026,
      ShellTerminal.Standard.NONE,
      TaskProfile.Environment.NONE,
      List.of(new TaskProfile.ToolNeed(TaskProfile.Tool.EXCEL, TaskProfile.When.MODULE_1, TaskProfile.Delivery.NEVER, null)),
      TaskProfile.GitRoot.TASK_FOLDER,
      "validation.error.big.size.workbook",
      Set.of()
   );
   public static final TaskProfile PROMPT_2026 = withoutJava("prompt2026", "PROMPT_2026");
   public static final TaskProfile PHP_2026 = new TaskProfile(
      "php2026",
      "PHP_2026",
      TaskProfile.Structure.CODE,
      TaskProfile.Buttons.HIDDEN,
      new TaskProfile.Run(TaskProfile.RunKind.COURSE_COMMAND, "php -S localhost:8000", List.of(), TaskProfile.WorkDir.TASK_FOLDER, Set.of()),
      TaskProfile.EntryPoint.COURSE_COMMAND,
      List.of("index.php"),
      List.of(),
      SolutionFileFilter.Profile.PHP_2026,
      ShellTerminal.Standard.TERMINAL,
      TaskProfile.Environment.PHP,
      List.of(
         new TaskProfile.ToolNeed(TaskProfile.Tool.PHP, TaskProfile.When.ON_RUN, TaskProfile.Delivery.HINT, "5.2"),
         new TaskProfile.ToolNeed(TaskProfile.Tool.COMPOSER, TaskProfile.When.ON_RUN, TaskProfile.Delivery.HINT, "28.2")
      ),
      Set.of()
   );
   public static final TaskProfileTable TABLE = TaskProfileTable.of(
      LEGACY,
      List.of(PYTHON_2026, JAVA_2026, GIT_2026, DOCKER_2026, KUBERNETES_2026, QA_2026, SQL_2026, TYPESCRIPT_2026, DATA_ANALYTICS_2026, PROMPT_2026, PHP_2026)
   );

   private TaskProfileRows() {
   }

   private static TaskProfile shellCourse(String family, String profession, List<TaskKind> kinds, List<TaskProfile.ToolNeed> tools) {
      return new TaskProfile(
         family,
         profession,
         TaskProfile.Structure.COURSE_2026,
         TaskProfile.Buttons.HIDDEN,
         TaskProfile.Run.NONE,
         TaskProfile.EntryPoint.COURSE_COMMAND,
         List.of(),
         kinds,
         SolutionFileFilter.Profile.SHELL_2026,
         ShellTerminal.Standard.SHELL_COURSE,
         TaskProfile.Environment.NONE,
         tools,
         SHELL_SWITCH
      );
   }

   private static TaskProfile withoutJava(String family, String profession) {
      return new TaskProfile(
         family,
         profession,
         TaskProfile.Structure.CODE,
         TaskProfile.Buttons.CODE,
         TaskProfile.Run.CODE,
         TaskProfile.EntryPoint.CODE,
         List.of(),
         List.of(),
         SolutionFileFilter.Profile.DEFAULT,
         ShellTerminal.Standard.NONE,
         TaskProfile.Environment.NONE,
         List.of(),
         Set.of()
      );
   }

   public static TaskProfile forKey(String key) {
      return TaskProfiles.forKey(TABLE, key, TaskProfiles.Switches.read());
   }
}
