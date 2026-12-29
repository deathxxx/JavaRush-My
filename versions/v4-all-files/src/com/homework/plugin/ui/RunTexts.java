package com.homework.plugin.ui;

import com.homework.plugin.client.RunErrorDecision;
import com.homework.plugin.client.dto.TaskErrorResult;
import com.homework.plugin.client.dto.v2.TaskRunBodyV2;
import com.homework.plugin.task.PartKey;
import java.util.Comparator;
import java.util.List;
import java.util.function.UnaryOperator;

public final class RunTexts {
   public static final String IDEA_ONLY_TITLE = "run.idea.only.title";
   public static final String IDEA_ONLY = "run.idea.only";
   public static final String SERVER_REFUSED_TITLE = "validation.error.server.refused.title";
   public static final String SERVER_REFUSED = "validation.error.server.refused";
   public static final String SIZE_LIMIT_FILE = "validation.error.big.size.file";
   public static final String SIZE_LIMIT_LARGEST = "validation.error.big.size.largest";
   public static final String SIZE_LIMIT_LARGEST_ITEM = "validation.error.big.size.largest.item";
   public static final int LARGEST_SHOWN = 3;
   public static final String INVALID_PATH_TITLE = "validation.error.invalid.path.title";
   public static final String INVALID_PATH = "validation.error.invalid.path";
   public static final String INVALID_PATH_NAME = "validation.error.invalid.path.name";
   public static final String INVALID_PATH_SUPPORT = "validation.error.invalid.path.support";
   public static final String ONLY_RESOURCES_TITLE = "validation.error.only.resources.title";
   public static final String ONLY_RESOURCES = "validation.error.only.resources";
   public static final List<String> TWO_ARGUMENTS = List.of(
      "validation.error.server.refused",
      "validation.error.invalid.path",
      "validation.error.invalid.path.name",
      "validation.error.invalid.path.support",
      "validation.error.only.resources",
      "validation.error.big.size.largest.item"
   );
   public static final List<String> ALL = List.of(
      "run.idea.only.title",
      "run.idea.only",
      "validation.error.server.refused.title",
      "validation.error.server.refused",
      "validation.error.big.size.file",
      "validation.error.big.size.largest",
      "validation.error.big.size.largest.item",
      "validation.error.invalid.path.title",
      "validation.error.invalid.path",
      "validation.error.invalid.path.name",
      "validation.error.invalid.path.support",
      "validation.error.only.resources.title",
      "validation.error.only.resources"
   );

   public static List<RunTexts.Sent> largest(List<TaskRunBodyV2.File> files) {
      return files == null
         ? List.of()
         : files.stream()
            .filter(f -> f != null && f.path != null && f.content != null)
            .map(f -> new RunTexts.Sent(f.path, decodedLength(f.content)))
            .filter(sent -> sent.bytes() > 0L)
            .sorted(Comparator.comparingLong(RunTexts.Sent::bytes).reversed())
            .limit(3L)
            .toList();
   }

   public static long decodedLength(String base64) {
      int n = base64.length();
      int pad = n > 0 && base64.charAt(n - 1) == '=' ? (n > 1 && base64.charAt(n - 2) == '=' ? 2 : 1) : 0;
      return n / 4L * 3L - pad;
   }

   private RunTexts() {
   }

   public static RunTexts.Message forKind(RunErrorDecision.Kind kind, UnaryOperator<String> dict, RunTexts.Context c) {
      return switch (kind) {
         case TASK_SOLVED -> new RunTexts.Message(
            dict.apply("validation.error.task.solved.title"), String.format(dict.apply("validation.error.task.solved"), c.task())
         );
         case TOO_MANY_PER_DAY -> new RunTexts.Message(dict.apply("validation.error.not.finished.title"), dict.apply("validation.error.to.many.per.day"));
         case TOO_MANY -> new RunTexts.Message(dict.apply("validation.error.not.finished.title"), dict.apply("validation.error.not.finished"));
         case NO_FILES -> new RunTexts.Message(
            dict.apply("validation.error.missed.files.title"), String.format(dict.apply("validation.error.missed.files"), c.task())
         );
         case SIZE_LIMIT -> new RunTexts.Message(
            dict.apply("validation.error.big.size.title"), String.format(dict.apply(c.sizeLimitTextKey()), c.task()) + largestLine(dict, c)
         );
         case SIZE_LIMIT_FILE -> new RunTexts.Message(
            dict.apply("validation.error.big.size.title"),
            String.format(dict.apply(c.sizeLimitTextKey()), c.task())
               + " "
               + String.format(
                  dict.apply("validation.error.big.size.file"),
                  HtmlSafeText.escape(shown(c.error().sizeLimit.path, c.taskFolder())),
                  kilobytesUp(c.error().sizeLimit.size),
                  kilobytesDown(c.error().sizeLimit.limit)
               )
         );
         case PREMIUM_PRO -> new RunTexts.Message(
            dict.apply("validation.error.premium.pro.title"), String.format(dict.apply("validation.error.premium.pro"), c.task())
         );
         case UNAVAILABLE_PREMIUM -> new RunTexts.Message(
            dict.apply("validation.error.unavailable.premium.title"),
            String.format(dict.apply("validation.error.unavailable.premium"), c.task(), c.subscriptionsLink())
         );
         case UNAVAILABLE -> new RunTexts.Message(
            dict.apply("validation.error.unavailable.title"), String.format(dict.apply("validation.error.unavailable"), c.task())
         );
         case SESSION_EXPIRED -> new RunTexts.Message(dict.apply("validation.error.session.title"), dict.apply("validation.error.session"));
         case NO_INTERNET -> new RunTexts.Message(
            dict.apply("validation.error.user.unavailable.title"), String.format(dict.apply("validation.error.user.unavailable"), c.task())
         );
         case NO_SERVER -> new RunTexts.Message(
            dict.apply("validation.error.server.unavailable.title"), String.format(dict.apply("validation.error.server.unavailable"), c.task())
         );
         case UNKNOWN -> new RunTexts.Message(dict.apply("validation.error.unknown.title"), String.format(dict.apply("validation.error.unknown"), c.task()));
         case SERVER_REFUSED -> new RunTexts.Message(
            dict.apply("validation.error.server.refused.title"), String.format(dict.apply("validation.error.server.refused"), c.task(), c.serverText())
         );
         case INVALID_PATH -> new RunTexts.Message(
            dict.apply("validation.error.invalid.path.title"),
            String.format(
               dict.apply(invalidPathText(c.error().invalidPath.reason)),
               c.task(),
               HtmlSafeText.escape(c.error().invalidPath.path == null ? "" : shown(c.error().invalidPath.path, c.taskFolder()))
            )
         );
         case ONLY_RESOURCES -> new RunTexts.Message(
            dict.apply("validation.error.only.resources.title"),
            String.format(
               dict.apply("validation.error.only.resources"),
               c.task(),
               FileProtocolTexts.listed(
                  c.error().onlyResources.stream().map(path -> shown(path, c.taskFolder())).toList(),
                  HtmlSafeText::escape,
                  dict.apply("file.protocol.and.more")
               )
            )
         );
      };
   }

   static String largestLine(UnaryOperator<String> dict, RunTexts.Context c) {
      if (c.largest() != null && !c.largest().isEmpty()) {
         List<String> items = c.largest()
            .stream()
            .map(
               sent -> String.format(
                  dict.apply("validation.error.big.size.largest.item"), HtmlSafeText.escape(shown(sent.path(), c.taskFolder())), kilobytesUp(sent.bytes())
               )
            )
            .toList();
         return " " + String.format(dict.apply("validation.error.big.size.largest"), String.join(", ", items));
      } else {
         return "";
      }
   }

   public static String invalidPathText(String reason) {
      if (reason == null) {
         return "validation.error.invalid.path";
      }

      return switch (reason) {
         case "BAD_NAME", "CASE_PAIR" -> "validation.error.invalid.path.name";
         case "OUTSIDE_TASK", "BAD_BASE64" -> "validation.error.invalid.path.support";
         default -> "validation.error.invalid.path";
      };
   }

   public static String taskFolder(String taskKey) {
      return taskKey == null ? null : PartKey.withoutSuffix(taskKey).replace('.', '/');
   }

   public static String shown(String path, String taskFolder) {
      if (path != null && taskFolder != null && !taskFolder.isEmpty()) {
         String prefix = taskFolder + "/";
         return path.startsWith(prefix) && path.length() > prefix.length() ? path.substring(prefix.length()) : path;
      } else {
         return path;
      }
   }

   public static String kilobytesUp(Long bytes) {
      return bytes == null ? "?" : Long.toString((bytes + 1023L) / 1024L);
   }

   public static String kilobytesDown(Long bytes) {
      return bytes == null ? "?" : Long.toString(bytes / 1024L);
   }

   public record Context(
      String task, String sizeLimitTextKey, String subscriptionsLink, String serverText, TaskErrorResult error, String taskFolder, List<RunTexts.Sent> largest
   ) {
      public Context(String task, String sizeLimitTextKey, String subscriptionsLink, String serverText, TaskErrorResult error, String taskFolder) {
         this(task, sizeLimitTextKey, subscriptionsLink, serverText, error, taskFolder, List.of());
      }
   }

   public record Message(String title, String text) {
   }

   public record Sent(String path, long bytes) {
   }
}
