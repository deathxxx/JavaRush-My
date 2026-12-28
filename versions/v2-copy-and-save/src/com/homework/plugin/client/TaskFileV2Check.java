package com.homework.plugin.client;

import com.homework.plugin.client.dto.v2.TaskFileV2;

public final class TaskFileV2Check {
   public static final String BINARY = "binary";
   public static final String TEXT = "text";

   private TaskFileV2Check() {
   }

   public static TaskFileV2Check.Problem problem(TaskFileV2 file) {
      if (file.path == null || file.path.isEmpty()) {
         return TaskFileV2Check.Problem.NO_PATH;
      } else if (file.content != null && file.url != null) {
         return TaskFileV2Check.Problem.CONTENT_AND_URL;
      } else if (file.content == null && file.url == null) {
         return TaskFileV2Check.Problem.NO_CONTENT;
      } else if (file.url != null && !readonly(file)) {
         return TaskFileV2Check.Problem.URL_NOT_READONLY;
      } else if (file.sha256 == null || file.size == null) {
         return TaskFileV2Check.Problem.NO_CHECKSUM;
      } else if (!isSha256(file.sha256)) {
         return TaskFileV2Check.Problem.BAD_SHA256;
      } else {
         return file.size < 0L ? TaskFileV2Check.Problem.BAD_SIZE : null;
      }
   }

   public static String kind(TaskFileV2 file) {
      return "text".equals(file.kind) ? "text" : "binary";
   }

   public static boolean readonly(TaskFileV2 file) {
      return Boolean.TRUE.equals(file.readonly);
   }

   static boolean isSha256(String value) {
      if (value.length() != 64) {
         return false;
      }

      for (int i = 0; i < value.length(); i++) {
         char c = value.charAt(i);
         boolean hex = c >= '0' && c <= '9' || c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F';
         if (!hex) {
            return false;
         }
      }

      return true;
   }

   public enum Problem {
      NO_PATH,
      NO_CONTENT,
      CONTENT_AND_URL,
      URL_NOT_READONLY,
      NO_CHECKSUM,
      BAD_SHA256,
      BAD_SIZE;
   }
}
