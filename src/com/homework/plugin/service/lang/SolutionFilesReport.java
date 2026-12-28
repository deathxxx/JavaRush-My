package com.homework.plugin.service.lang;

import java.util.List;

public final class SolutionFilesReport {
   private static final int FOLDERS_NAMED = 5;

   private SolutionFilesReport() {
   }

   public static String summary(String taskKey, int sent, int filtered, int binary) {
      return summary(taskKey, sent, filtered, binary, 0);
   }

   public static String summary(String taskKey, int sent, int filtered, int binary, int vanished) {
      return summary(taskKey, sent, filtered, binary, vanished, List.of());
   }

   public static String summary(String taskKey, int sent, int filtered, int binary, int vanished, List<String> skippedFolders) {
      return summary(taskKey, sent, filtered, binary, vanished, skippedFolders, List.of());
   }

   public static String summary(String taskKey, int sent, int filtered, int binary, int vanished, List<String> skippedFolders, List<String> skippedLarge) {
      int folders = skippedFolders == null ? 0 : skippedFolders.size();
      int large = skippedLarge == null ? 0 : skippedLarge.size();
      if (filtered == 0 && binary == 0 && vanished == 0 && folders == 0 && large == 0) {
         return null;
      }

      StringBuilder text = new StringBuilder("Solution for ").append(taskKey).append(": sent ").append(sent).append(" file(s)");
      if (filtered > 0) {
         text.append(", skipped ").append(filtered).append(" by the send filter");
      }

      if (binary > 0) {
         text.append(", skipped ").append(binary).append(" binary");
      }

      if (vanished > 0) {
         text.append(", skipped ").append(vanished).append(" that vanished while reading");
      }

      if (folders > 0) {
         text.append(", skipped ").append(folders).append(" folder(s): ").append(String.join(", ", skippedFolders.subList(0, Math.min(folders, 5))));
         if (folders > 5) {
            text.append(", ...");
         }
      }

      if (large > 0) {
         text.append(", skipped ").append(large).append(" large file(s): ").append(String.join(", ", skippedLarge.subList(0, Math.min(large, 5))));
         if (large > 5) {
            text.append(", ...");
         }
      }

      return text.toString();
   }

   public static String cancelled(String taskKey, String relativePath) {
      return "Solution for " + taskKey + ": CANCELLED, cannot read " + relativePath + " — nothing was sent";
   }

   public static String relativePath(String taskRoot, String file) {
      if (file == null) {
         return "";
      }

      String normalizedFile = file.replace('\\', '/');
      if (taskRoot != null) {
         String normalizedRoot = taskRoot.replace('\\', '/');
         if (!normalizedRoot.endsWith("/")) {
            normalizedRoot = normalizedRoot + "/";
         }

         if (normalizedFile.startsWith(normalizedRoot)) {
            return normalizedFile.substring(normalizedRoot.length());
         }
      }

      int lastSlash = normalizedFile.lastIndexOf(47);
      return lastSlash < 0 ? normalizedFile : normalizedFile.substring(lastSlash + 1);
   }
}
