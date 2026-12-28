package com.homework.plugin.service.lang;

public final class GradleSyncEvents {
   public static final String GRADLE = "GRADLE";
   public static final String RESOLVE_PROJECT = "RESOLVE_PROJECT";

   private GradleSyncEvents() {
   }

   public static boolean isSync(String systemId, String taskType) {
      return "GRADLE".equals(systemId) && "RESOLVE_PROJECT".equals(taskType);
   }

   public static boolean isStudentUnlink(String systemId, boolean unlinkedByUs) {
      return "GRADLE".equals(systemId) && !unlinkedByUs;
   }

   public static boolean isStudentLink(String systemId, boolean linkingByUs) {
      return "GRADLE".equals(systemId) && !linkingByUs;
   }
}
