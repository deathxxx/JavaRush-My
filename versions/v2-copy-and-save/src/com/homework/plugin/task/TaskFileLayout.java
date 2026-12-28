package com.homework.plugin.task;

public final class TaskFileLayout {
   private TaskFileLayout() {
   }

   public static String destination(String packagePath, String marker, String serverPath) {
      if (packagePath != null && serverPath != null && !serverPath.isBlank()) {
         String path = serverPath.replace('\\', '/');
         if (path.startsWith(packagePath)) {
            return path;
         }

         String tail = tailAfter(packagePath, marker);
         if (tail != null && !tail.isEmpty()) {
            int at = path.indexOf(tail);
            if (at >= 0) {
               return join(packagePath, path.substring(at + tail.length()));
            }
         }

         return join(packagePath, path);
      } else {
         return null;
      }
   }

   public static boolean matchesTask(String packagePath, String marker, String serverPath) {
      if (packagePath != null && serverPath != null) {
         String path = serverPath.replace('\\', '/');
         if (path.startsWith(packagePath)) {
            return true;
         }

         String tail = tailAfter(packagePath, marker);
         return tail != null && !tail.isEmpty() && path.contains(tail);
      } else {
         return false;
      }
   }

   public static String inside(String packagePath, String remainder) {
      return packagePath != null && remainder != null ? join(packagePath, remainder.replace('\\', '/')) : null;
   }

   private static String tailAfter(String packagePath, String marker) {
      if (marker != null && !marker.isEmpty()) {
         int at = packagePath.indexOf(marker);
         return at < 0 ? null : packagePath.substring(at + marker.length());
      } else {
         return null;
      }
   }

   private static String join(String left, String right) {
      String tail = right.startsWith("/") ? right.substring(1) : right;
      if (tail.isEmpty()) {
         return left;
      } else {
         return left.endsWith("/") ? left + tail : left + "/" + tail;
      }
   }
}
