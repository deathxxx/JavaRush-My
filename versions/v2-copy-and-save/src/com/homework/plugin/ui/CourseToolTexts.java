package com.homework.plugin.ui;

import java.util.List;
import java.util.Map;

public final class CourseToolTexts {
   public static final String MISSING_TITLE = "course.tool.missing.title";
   public static final String MISSING_TITLE_MANY = "course.tool.missing.title.many";
   public static final String MISSING_LECTURE = "course.tool.missing.lecture";
   public static final String MISSING_INSTALLER = "course.tool.missing.installer";
   public static final String MISSING_TAIL = "course.tool.missing.tail";
   public static final String STILL_MISSING = "course.tool.still.missing";
   public static final String FOUND_TITLE = "course.tool.found.title";
   public static final String FOUND_TITLE_MANY = "course.tool.found.title.many";
   public static final String FOUND = "course.tool.found";
   public static final String FOUND_NEW_TAB = "course.tool.found.newtab";
   public static final String FOUND_RESTART = "course.tool.found.restart";
   public static final String FOUND_PROFILE = "course.tool.found.profile";
   public static final String RECHECK = "course.tool.recheck";
   public static final String HOW_TO = "course.tool.howto";
   public static final String MUTE = "course.tool.mute";
   public static final List<String> ALL = List.of(
      "course.tool.missing.title",
      "course.tool.missing.title.many",
      "course.tool.missing.lecture",
      "course.tool.missing.installer",
      "course.tool.missing.tail",
      "course.tool.still.missing",
      "course.tool.found.title",
      "course.tool.found.title.many",
      "course.tool.found",
      "course.tool.found.newtab",
      "course.tool.found.restart",
      "course.tool.found.profile",
      "course.tool.recheck",
      "course.tool.howto",
      "course.tool.mute"
   );
   public static final Map<String, Integer> ARGUMENTS = Map.ofEntries(
      Map.entry("course.tool.missing.title", 1),
      Map.entry("course.tool.missing.title.many", 1),
      Map.entry("course.tool.missing.lecture", 3),
      Map.entry("course.tool.missing.installer", 1),
      Map.entry("course.tool.found.title", 1),
      Map.entry("course.tool.found.title.many", 1),
      Map.entry("course.tool.found", 2),
      Map.entry("course.tool.found.newtab", 2),
      Map.entry("course.tool.found.restart", 2),
      Map.entry("course.tool.found.profile", 2)
   );

   private CourseToolTexts() {
   }
}
