package com.homework.plugin.mentor;

import java.util.Map;
import java.util.UUID;

public final class MentorTerminalLabel {
   public static final String PID = "HITECHRUSH_IDE_PID";
   public static final String TAB = "HITECHRUSH_IDE_TAB";

   private MentorTerminalLabel() {
   }

   public static void put(Map<String, String> envs, long pid, String tab) {
      envs.put("HITECHRUSH_IDE_PID", Long.toString(pid));
      envs.put("HITECHRUSH_IDE_TAB", tab);
   }

   public static String newTab() {
      return UUID.randomUUID().toString();
   }

   public static boolean enabled(String mentorFilesProperty) {
      return MentorCheckFile.enabled(mentorFilesProperty);
   }

   public static long idePid() {
      return ProcessHandle.current().pid();
   }
}
