package com.homework.plugin.mentor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class StyleRecord {
   public static final int SCHEMA = 1;
   public static final int LIMIT = 200;
   public static final String REASON_PARSE_FAILED = "parse_failed";
   public static final String REASON_NOT_STARTED = "not_started";
   public static final String PARSE_FAILURE_KEY = "general.exception";
   private static final ObjectMapper MAPPER = new ObjectMapper();
   private static final Comparator<StyleRecord.Issue> ORDER = Comparator.comparing(StyleRecord.Issue::file, Comparator.nullsLast(Comparator.naturalOrder()))
      .thenComparingInt(StyleRecord.Issue::line)
      .thenComparingInt(StyleRecord.Issue::column);

   private StyleRecord() {
   }

   public static String severity(String checkstyleName) {
      String var10000;
      if (checkstyleName == null) {
         var10000 = null;
      } else {
         switch (checkstyleName) {
            case "error":
            case "warning":
            case "info":
               var10000 = checkstyleName;
               break;
            default:
               var10000 = null;
         }
      }

      return var10000;
   }

   public static String rule(String moduleId, String sourceName) {
      if (moduleId != null && !moduleId.isBlank()) {
         return moduleId;
      }

      if (sourceName == null) {
         return null;
      }

      String simple = sourceName.substring(sourceName.lastIndexOf(46) + 1);
      return simple.endsWith("Check") && simple.length() > "Check".length() ? simple.substring(0, simple.length() - "Check".length()) : simple;
   }

   public static String firstLine(String message) {
      if (message == null) {
         return null;
      }

      int end = message.indexOf(10);
      return (end < 0 ? message : message.substring(0, end)).strip();
   }

   public static String running(StyleRecord.Style style) {
      return render(style, "running", null, null, List.of(), null);
   }

   public static String done(StyleRecord.Style style, Instant finishedAt, List<StyleRecord.Issue> issues, boolean parseFailed, int files) {
      return render(style, parseFailed ? "refused" : "done", finishedAt, parseFailed ? "parse_failed" : null, issues, files);
   }

   public static String notStarted(StyleRecord.Style style, Instant finishedAt) {
      return render(style, "refused", finishedAt, "not_started", List.of(), null);
   }

   private static String render(StyleRecord.Style style, String state, Instant finishedAt, String reason, List<StyleRecord.Issue> issues, Integer files) {
      List<StyleRecord.Issue> kept = new ArrayList<>();

      for (StyleRecord.Issue issue : issues) {
         if (issue != null && issue.severity() != null) {
            kept.add(issue);
         }
      }

      kept.sort(ORDER);
      ObjectNode root = MAPPER.createObjectNode();
      root.put("schema", 1);
      root.put("kind", "style");
      root.put("source", "local");
      root.put("taskKey", style.taskKey());
      CheckRecord.putOwner(root, style.owner());
      root.put("state", state);
      root.put("startedAt", CheckRecord.stamp(style.startedAt()));
      root.put("finishedAt", CheckRecord.stamp(finishedAt));
      root.put("reason", reason);
      root.put("files", files);
      ArrayNode errors = root.putArray("errors");

      for (StyleRecord.Issue issue : kept.subList(0, Math.min(kept.size(), 200))) {
         errors.addObject()
            .put("file", RunRecord.wellFormed(issue.file()))
            .put("line", issue.line())
            .put("column", issue.column())
            .put("severity", issue.severity())
            .put("message", RunRecord.wellFormed(firstLine(issue.message())))
            .put("rule", issue.rule());
      }

      root.put("total", kept.size());
      root.put("truncated", kept.size() > 200);
      CheckRecord.putPlugin(root, style.plugin());
      return CheckRecord.pretty(root);
   }

   public record Issue(String file, int line, int column, String severity, String message, String rule) {
   }

   public record Style(String taskKey, Instant startedAt, CheckRecord.Plugin plugin, CheckRecord.Owner owner) {
      public Style(String taskKey, Instant startedAt, CheckRecord.Plugin plugin) {
         this(taskKey, startedAt, plugin, null);
      }
   }
}
