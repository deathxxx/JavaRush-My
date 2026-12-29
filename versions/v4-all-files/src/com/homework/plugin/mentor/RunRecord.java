package com.homework.plugin.mentor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Instant;
import java.util.List;

public final class RunRecord {
   public static final int SCHEMA = 1;
   public static final String REASON_BEFORE_RUN_FAILED = "before_run_failed";
   public static final String REASON_START_FAILED = "start_failed";
   public static final String REASON_BUILD_FAILED = "build_failed";
   public static final String REASON_NO_INTERPRETER = "no_interpreter";
   public static final String REASON_NO_JDK = "no_jdk";
   public static final String REASON_NOT_LINKED = "not_linked";
   public static final String REASON_NO_ENTRY = "no_entry";
   public static final String REASON_WRONG_IDE = "wrong_ide";
   public static final String REASON_TOOL_MISSING = "tool_missing";
   public static final String REASON_BUILD_ONLY = "build_only";
   public static final String REASON_OPENED_IN_BROWSER = "opened_in_browser";
   private static final ObjectMapper MAPPER = new ObjectMapper();
   public static final String INPUT_BY_STUDENT = "student";
   public static final String INPUT_BY_API = "api";
   public static final int INPUT_LIMIT = 65536;
   public static final int CONSOLE_HEAD = 262144;
   public static final int CONSOLE_TAIL = 262144;

   private RunRecord() {
   }

   public static String running(RunRecord.Run run) {
      return running(run, RunRecord.Live.EMPTY);
   }

   public static String running(RunRecord.Run run, RunRecord.Live live) {
      return render(run, "running", null, null, null, null, live, List.of());
   }

   public static String done(RunRecord.Run run, Instant finishedAt, int exitCode, OutputCapture.Snapshot stdout, OutputCapture.Snapshot stderr) {
      return done(run, finishedAt, exitCode, new RunRecord.Live(stdout, stderr, null, List.of(), false));
   }

   public static String done(RunRecord.Run run, Instant finishedAt, int exitCode, RunRecord.Live live) {
      return render(run, "done", finishedAt, exitCode, null, null, live, List.of());
   }

   public static String notStarted(RunRecord.Run run, Instant finishedAt, String reason, List<RunRecord.CompileError> compilation) {
      return notStarted(run, finishedAt, reason, compilation, null);
   }

   public static String notStarted(RunRecord.Run run, Instant finishedAt, String reason, List<RunRecord.CompileError> compilation, String message) {
      return render(run, "not_started", finishedAt, null, reason, message, RunRecord.Live.EMPTY, compilation == null ? List.of() : compilation);
   }

   public static String plainMessage(String title, String body) {
      StringBuilder text = new StringBuilder();

      for (String part : new String[]{title, body}) {
         String plain = plain(part);
         if (!plain.isEmpty()) {
            if (text.length() > 0) {
               text.append('\n');
            }

            text.append(plain);
         }
      }

      return text.length() == 0 ? null : text.toString();
   }

   private static String plain(String html) {
      if (html == null) {
         return "";
      }

      String text = html.replaceAll("(?i)<br\\s*/?>|</p>|</li>|</div>", "\n").replaceAll("<[^>]*>", "");
      text = text.replace("&lt;", "<")
         .replace("&gt;", ">")
         .replace("&quot;", "\"")
         .replace("&#39;", "'")
         .replace("&#x27;", "'")
         .replace("&nbsp;", " ")
         .replace("&amp;", "&");
      return text.replaceAll("[ \t]*\n[ \t]*", "\n").replaceAll("\n{2,}", "\n").strip();
   }

   public static String consoleText(OutputCapture.Snapshot console) {
      if (!console.truncated()) {
         return wellFormed(console.head() + console.tail());
      }

      long skipped = console.chars() - console.head().length() - console.tail().length();
      return wellFormed(console.head() + "\n[… " + skipped + " characters skipped …]\n" + console.tail());
   }

   private static String render(
      RunRecord.Run run,
      String state,
      Instant finishedAt,
      Integer exitCode,
      String reason,
      String message,
      RunRecord.Live live,
      List<RunRecord.CompileError> compilation
   ) {
      OutputCapture.Snapshot stdout = live.stdout();
      OutputCapture.Snapshot stderr = live.stderr();
      ObjectNode root = MAPPER.createObjectNode();
      root.put("schema", 1);
      root.put("kind", "run");
      root.put("source", "local");
      root.put("taskKey", run.taskKey());
      CheckRecord.putOwner(root, run.owner());
      root.put("state", state);
      root.put("startedBy", run.startedBy());
      root.put("executor", run.executor());
      root.put("startedAt", CheckRecord.stamp(run.startedAt()));
      root.put("finishedAt", CheckRecord.stamp(finishedAt));
      root.put("outputAt", CheckRecord.stamp(live.outputAt()));
      root.put("exitCode", exitCode);
      root.put("reason", reason);
      root.put("message", wellFormed(message));
      output(root.putObject("stdout"), stdout);
      output(root.putObject("stderr"), stderr);
      ArrayNode errors = root.putArray("compilation");

      for (RunRecord.CompileError error : compilation) {
         errors.addObject()
            .put("file", wellFormed(error.file()))
            .put("line", error.line())
            .put("column", error.column())
            .put("message", wellFormed(error.message()));
      }

      ArrayNode input = root.putArray("input");

      for (RunRecord.Input line : live.input()) {
         input.addObject().put("at", CheckRecord.stamp(line.at())).put("by", line.by()).put("text", wellFormed(line.text()));
      }

      root.put("inputTruncated", live.inputTruncated());
      CheckRecord.putPlugin(root, run.plugin());
      return CheckRecord.pretty(root);
   }

   private static void output(ObjectNode node, OutputCapture.Snapshot snapshot) {
      node.put("head", wellFormed(snapshot.head()));
      node.put("tail", wellFormed(snapshot.tail()));
      node.put("chars", snapshot.chars());
      node.put("truncated", snapshot.truncated());
   }

   static String wellFormed(String text) {
      if (text == null) {
         return null;
      }

      StringBuilder out = null;

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         boolean lone = Character.isHighSurrogate(c)
            ? i + 1 >= text.length() || !Character.isLowSurrogate(text.charAt(i + 1))
            : Character.isLowSurrogate(c) && (i == 0 || !Character.isHighSurrogate(text.charAt(i - 1)));
         if (lone && out == null) {
            out = new StringBuilder(text.length()).append(text, 0, i);
         }

         if (out != null) {
            out.append(lone ? '�' : c);
         }
      }

      return out == null ? text : out.toString();
   }

   public record CompileError(String file, int line, int column, String message) {
   }

   public record Input(Instant at, String by, String text) {
   }

   public record Live(OutputCapture.Snapshot stdout, OutputCapture.Snapshot stderr, Instant outputAt, List<RunRecord.Input> input, boolean inputTruncated) {
      public static final RunRecord.Live EMPTY = new RunRecord.Live(OutputCapture.Snapshot.EMPTY, OutputCapture.Snapshot.EMPTY, null, List.of(), false);
   }

   public record Run(String taskKey, String executor, Instant startedAt, CheckRecord.Plugin plugin, String startedBy, CheckRecord.Owner owner) {
      public Run(String taskKey, String executor, Instant startedAt, CheckRecord.Plugin plugin) {
         this(taskKey, executor, startedAt, plugin, null, null);
      }
   }
}
