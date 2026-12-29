package com.homework.plugin.service;

public final class CourseProjectMatch {
   private CourseProjectMatch() {
   }

   public static boolean isOurs(String openProjectName, String openProjectPath, String neededProjectName, String userId) {
      if (isBlank(neededProjectName) || openProjectName == null) {
         return false;
      } else if (!openProjectName.equals(neededProjectName)) {
         return false;
      } else if (ProjectBackup.inCopy(openProjectPath)) {
         return false;
      } else if (isBlank(userId)) {
         return true;
      } else {
         return isBlank(openProjectPath) ? true : belongsToStudent(openProjectPath, userId);
      }
   }

   public static boolean belongsToStudent(String path, String userId) {
      return !isBlank(path) && !isBlank(userId) ? hasSegment(path, userId.strip()) : false;
   }

   private static boolean hasSegment(String path, String segment) {
      for (String part : path.split("[/\\\\]")) {
         if (part.equals(segment)) {
            return true;
         }
      }

      return false;
   }

   private static boolean isBlank(String value) {
      return value == null || value.isBlank();
   }
}
