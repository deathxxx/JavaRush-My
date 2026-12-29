package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class TaskProfiles {
   private TaskProfiles() {
   }

   public static TaskProfile forKey(TaskProfileTable table, String key, TaskProfiles.Switches switches) {
      return applied(table, table.rowForKey(key), switches);
   }

   public static TaskProfile forCourse(TaskProfileTable table, String profession, TaskProfiles.Switches switches) {
      return applied(table, table.rowForCourse(profession), switches);
   }

   public static TaskKind kindOf(TaskProfile row, Collection<String> rootNames, String key) {
      Collection<String> names = rootNames == null ? List.of() : rootNames;

      for (TaskKind kind : row.kinds()) {
         if (kind.buildFile() != null && names.contains(kind.buildFile())) {
            return kind;
         }
      }

      if (key != null) {
         for (TaskKind kind : row.kinds()) {
            if (kind.keyMask() != null && Pattern.compile(kind.keyMask()).matcher(key).find()) {
               return kind;
            }
         }
      }

      for (TaskKind kind : row.kinds()) {
         if (kind.isPlain()) {
            return kind;
         }
      }

      return null;
   }

   public static TaskProfile.Run runOf(TaskProfile row, TaskKind kind) {
      return kind != null && kind.run() != null ? kind.run() : row.run();
   }

   public static TaskProfile.EntryPoint entryPointOf(TaskProfile row, TaskKind kind) {
      return kind != null && kind.entryPoint() != null ? kind.entryPoint() : row.entryPoint();
   }

   public static ShellTerminal.Standard strongerTerminal(ShellTerminal.Standard byCourse, ShellTerminal.Standard byTask) {
      return strength(byCourse) >= strength(byTask) ? byCourse : byTask;
   }

   private static int strength(ShellTerminal.Standard standard) {
      return switch (standard) {
         case SHELL_COURSE -> 2;
         case TERMINAL -> 1;
         case NONE -> 0;
      };
   }

   private static TaskProfile applied(TaskProfileTable table, TaskProfile row, TaskProfiles.Switches switches) {
      if (!row.isLegacy() && (!switches.shellCourses() || !switches.jdkByCourse() || !switches.taskGitRoots())) {
         Set<TaskProfile.Field> off = EnumSet.noneOf(TaskProfile.Field.class);
         if (!switches.shellCourses()) {
            off.addAll(row.behindShellSwitch());
         }

         if (!switches.jdkByCourse()) {
            off.add(TaskProfile.Field.ENVIRONMENT);
         }

         if (!switches.taskGitRoots()) {
            off.add(TaskProfile.Field.GIT_ROOT);
         }

         return off.isEmpty() ? row : row.withFieldsOf(table.legacy(), off);
      } else {
         return row;
      }
   }

   public static List<String> coursesWithoutJdk(TaskProfileTable table) {
      List<String> courses = new ArrayList<>();

      for (TaskProfile row : table.rows()) {
         if (row.environment() != TaskProfile.Environment.JDK) {
            courses.add(row.profession());
         }
      }

      return List.copyOf(courses);
   }

   public record Switches(boolean shellCourses, boolean jdkByCourse, boolean taskGitRoots) {
      public static final String TASK_GIT_ROOTS = "javarush.plugin.task-git-roots";
      public static final TaskProfiles.Switches ON = new TaskProfiles.Switches(true, true, true);

      public Switches(boolean shellCourses, boolean jdkByCourse) {
         this(shellCourses, jdkByCourse, true);
      }

      public static TaskProfiles.Switches of(String rawShellCourses, String rawJdkByCourse) {
         return of(rawShellCourses, rawJdkByCourse, null);
      }

      public static TaskProfiles.Switches of(String rawShellCourses, String rawJdkByCourse, String rawTaskGitRoots) {
         return new TaskProfiles.Switches(ShellCourses.enabled(rawShellCourses), CourseJdk.enabled(rawJdkByCourse), ShellCourses.enabled(rawTaskGitRoots));
      }

      public static TaskProfiles.Switches read() {
         return of(
            System.getProperty("javarush.plugin.shell-courses"),
            System.getProperty("javarush.plugin.jdk-by-course"),
            System.getProperty("javarush.plugin.task-git-roots")
         );
      }
   }
}
