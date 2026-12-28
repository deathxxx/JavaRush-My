package com.homework.plugin.task;

import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TaskKey {
   private static final String SQL_SEGMENT = ".sql.";
   private static final String WEB_SEGMENT = ".web.";
   private static final String JAVA_SEGMENT = ".java.";
   private static final String PYTHON_2026_SEGMENT = ".python2026.";
   private static final String JAVA_2026_SEGMENT = ".java2026.";
   private static final TaskProfile.Structure COURSE_2026 = TaskProfile.Structure.COURSE_2026;
   private static final Pattern SPRING_QUEST = Pattern.compile("\\.java\\.spring\\d+\\.");
   private static final Pattern LEVEL_SEGMENT = Pattern.compile("\\.level(\\d+)");
   private static final Pattern CLASSIC_JAVA = Pattern.compile("^[^.]+\\.[^.]+\\.(task|games)\\.");
   private static final Pattern VIDEO_TASK = Pattern.compile("\\.video\\d*$");

   private TaskKey() {
   }

   public static boolean isSqlCourse(String normalizedKey) {
      return normalizedKey != null && normalizedKey.contains(".sql.");
   }

   public static boolean isWebCourse(String normalizedKey) {
      return normalizedKey != null && normalizedKey.contains(".web.");
   }

   public static boolean isJava25Course(String normalizedKey) {
      return normalizedKey != null && normalizedKey.contains(".java.") && !isSpringCourse(normalizedKey);
   }

   public static boolean isSpringCourse(String normalizedKey) {
      return normalizedKey != null && SPRING_QUEST.matcher(normalizedKey).find();
   }

   public static boolean isPython2026(String normalizedKey) {
      return normalizedKey != null && normalizedKey.contains(".python2026.");
   }

   public static boolean isJava2026(String normalizedKey) {
      return normalizedKey != null && normalizedKey.contains(".java2026.");
   }

   public static boolean isCourse2026(String normalizedKey) {
      return TaskProfileRows.forKey(normalizedKey).structure() == COURSE_2026;
   }

   public static Optional<String> questPrefixOf(String key) {
      if (key == null) {
         return Optional.empty();
      }

      String lowered = key.toLowerCase(Locale.ROOT);
      Matcher matcher = LEVEL_SEGMENT.matcher(lowered);
      return matcher.find() && matcher.start() != 0 ? Optional.of(lowered.substring(0, matcher.start())) : Optional.empty();
   }

   public static OptionalInt levelOf(String key) {
      if (key == null) {
         return OptionalInt.empty();
      }

      Matcher matcher = LEVEL_SEGMENT.matcher(key.toLowerCase(Locale.ROOT));
      if (!matcher.find()) {
         return OptionalInt.empty();
      }

      try {
         return OptionalInt.of(Integer.parseInt(matcher.group(1)));
      } catch (NumberFormatException e) {
         return OptionalInt.empty();
      }
   }

   public static boolean isJavaCourse(String normalizedKey) {
      return normalizedKey != null && !isSqlCourse(normalizedKey) && !VIDEO_TASK.matcher(normalizedKey).find()
         ? isJava2026(normalizedKey) || normalizedKey.contains(".java.") || CLASSIC_JAVA.matcher(normalizedKey).find()
         : false;
   }
}
