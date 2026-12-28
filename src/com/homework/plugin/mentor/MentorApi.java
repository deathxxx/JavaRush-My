package com.homework.plugin.mentor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.HexFormat;
import java.util.List;

public final class MentorApi {
   public static final int API_VERSION = 1;
   public static final List<String> CAPABILITIES = List.of(
      "info", "task", "focus", "open", "highlight", "condition", "validate", "run", "style", "openTask", "validateStudent", "input", "nextTask"
   );
   public static final String SERVICE = "javarush-ai";
   public static final int SELECTION_LIMIT = 500;
   private static final ObjectMapper MAPPER = new ObjectMapper();
   private static final SecureRandom RANDOM = new SecureRandom();
   public static final int HIGHLIGHT_SECONDS = 30;
   public static final int BODY_LIMIT = 65536;
   public static final int NOTE_LIMIT = 300;
   public static final int VALIDATE_PAUSE_SECONDS = 60;
   public static final int VALIDATE_DAILY = 20;
   public static final String BY_STUDENT = "student";
   public static final int STUDENT_VALIDATE_PAUSE_SECONDS = 5;
   public static final int STUDENT_VALIDATE_DAILY = 100;
   public static final int API_VALIDATE_DAILY = 50;
   public static final String API_DAILY = "api_daily";
   public static final String VALIDATE_LIMIT_SWITCH = "javarush.plugin.mentor.validate-limit";

   private MentorApi() {
   }

   public static String newToken() {
      byte[] bytes = new byte[32];
      RANDOM.nextBytes(bytes);
      return HexFormat.of().formatHex(bytes);
   }

   public static boolean fromBrowser(String origin, String referer) {
      return origin != null && !origin.isEmpty() || referer != null && !referer.isEmpty();
   }

   public static boolean authorized(String authorization, String token) {
      if (authorization != null && token != null && !token.isEmpty() && authorization.startsWith("Bearer ")) {
         byte[] given = authorization.substring("Bearer ".length()).trim().getBytes(StandardCharsets.US_ASCII);
         return MessageDigest.isEqual(given, token.getBytes(StandardCharsets.US_ASCII));
      } else {
         return false;
      }
   }

   public static MentorApi.Gate gate(boolean enabled, String origin, String referer, boolean loopback, String authorization, String token) {
      if (fromBrowser(origin, referer)) {
         return MentorApi.Gate.BROWSER;
      } else if (!loopback) {
         return MentorApi.Gate.NOT_LOCAL;
      } else if (!enabled) {
         return MentorApi.Gate.OFF;
      } else {
         return authorized(authorization, token) ? MentorApi.Gate.PASS : MentorApi.Gate.UNAUTHORIZED;
      }
   }

   public static int selectionLastLine(int endLine, int endColumn, int startLine) {
      return endColumn == 0 && endLine > startLine ? endLine - 1 : endLine;
   }

   public static String command(String uri) {
      if (uri == null) {
         return null;
      }

      String prefix = "/api/javarush-ai/v1/";
      String path = uri.contains("?") ? uri.substring(0, uri.indexOf(63)) : uri;
      if (!path.startsWith(prefix)) {
         return null;
      }

      String rest = path.substring(prefix.length());
      return !rest.isEmpty() && !rest.contains("/") ? rest : null;
   }

   public static String refusal(String code) {
      return render(MAPPER.createObjectNode().put("code", code));
   }

   public static String task(MentorApi.TaskView task) {
      if (task != null && task.key() != null) {
         ObjectNode root = MAPPER.createObjectNode().put("code", "OK").put("key", task.key()).put("title", task.title()).put("dir", task.dir());
         ArrayNode buttons = root.putArray("buttons");
         task.buttons().forEach(buttons::add);
         return render(root);
      } else {
         return refusal("NO_TASK");
      }
   }

   public static String focus(MentorApi.FocusView focus, MentorApi.TerminalView terminal) {
      ObjectNode root = MAPPER.createObjectNode().put("code", "OK");
      MentorApi.TerminalView seen = terminal == null ? MentorApi.TerminalView.UNKNOWN : terminal;
      root.putObject("terminal")
         .put("frameActive", seen.frameActive())
         .put("toolWindowVisible", seen.toolWindowVisible())
         .put("toolWindowFocused", seen.toolWindowFocused());
      if (focus != null && focus.activeFile() != null) {
         root.put("activeFile", focus.activeFile());
         root.put("caretLine", focus.caretLine());
         if (focus.selectionText() != null && !focus.selectionText().isEmpty()) {
            String text = focus.selectionText();
            boolean cut = text.length() > 500;
            ObjectNode selection = root.putObject("selection");
            selection.put("file", focus.activeFile());
            selection.put("from", focus.selectionFrom());
            selection.put("to", focus.selectionTo());
            selection.put("text", RunRecord.wellFormed(cut ? text.substring(0, 500) : text));
            selection.put("truncated", cut);
         } else {
            root.putNull("selection");
         }

         return render(root);
      } else {
         root.putNull("activeFile");
         root.putNull("caretLine");
         root.putNull("selection");
         return render(root);
      }
   }

   public static boolean limitsOn(String property) {
      return property == null || !"false".equalsIgnoreCase(property.trim());
   }

   public static MentorApi.Limit validateLimit(ZonedDateTime now, long lastEndedMillis, int todayCount) {
      return validateLimit(now, lastEndedMillis, todayCount, 60, 20);
   }

   public static MentorApi.Limit studentValidateLimit(ZonedDateTime now, long lastEndedMillis, int todayCount) {
      return validateLimit(now, lastEndedMillis, todayCount, 5, 100);
   }

   public static MentorApi.Limit withApiDaily(MentorApi.Limit own, ZonedDateTime now, int apiToday) {
      if (own != null && "daily".equals(own.reason())) {
         return own;
      } else if (apiToday >= 50) {
         ZonedDateTime midnight = now.toLocalDate().plusDays(1L).atStartOfDay(now.getZone());
         return new MentorApi.Limit("api_daily", ceilSeconds(Duration.between(now, midnight).toMillis()));
      } else {
         return own;
      }
   }

   static MentorApi.Limit validateLimit(ZonedDateTime now, long lastEndedMillis, int todayCount, int pauseSeconds, int daily) {
      if (todayCount >= daily) {
         ZonedDateTime midnight = now.toLocalDate().plusDays(1L).atStartOfDay(now.getZone());
         return new MentorApi.Limit("daily", ceilSeconds(Duration.between(now, midnight).toMillis()));
      } else {
         long since = now.toInstant().toEpochMilli() - lastEndedMillis;
         long pause = pauseSeconds * 1000L;
         return lastEndedMillis > 0L && since >= 0L && since < pause ? new MentorApi.Limit("pause", ceilSeconds(pause - since)) : null;
      }
   }

   private static long ceilSeconds(long millis) {
      return Math.max(1L, (millis + 999L) / 1000L);
   }

   public static int countToday(String storedDay, int storedCount, LocalDate today) {
      return today.toString().equals(storedDay) ? Math.max(0, storedCount) : 0;
   }

   public static boolean sameTask(String requestedKey, String currentKey) {
      return currentKey != null && (requestedKey == null || requestedKey.equals(currentKey));
   }

   public static String leverRefusal(String requestedKey, String currentKey, MentorApi.TaskView view, String button) {
      if (view != null && sameTask(requestedKey, currentKey) && currentKey.equals(view.key())) {
         return view.buttons().contains(button) ? null : "NO_BUTTON";
      } else {
         return "NO_TASK";
      }
   }

   public static MentorApi.OpenTask openTask(String key, boolean validating, String currentKey, boolean inTree, boolean opensOnClick) {
      if (key == null || key.isBlank()) {
         return MentorApi.OpenTask.NOT_IN_COURSE;
      } else if (validating) {
         return MentorApi.OpenTask.BUSY;
      } else if (key.equals(currentKey)) {
         return MentorApi.OpenTask.CURRENT;
      } else if (!inTree) {
         return MentorApi.OpenTask.ASK_SERVER;
      } else {
         return opensOnClick ? MentorApi.OpenTask.OPEN : MentorApi.OpenTask.UNAVAILABLE;
      }
   }

   public static String openTaskByKey(boolean answered, boolean found, boolean opensOnClick) {
      if (!answered) {
         return "ERROR";
      } else if (!found) {
         return "NOT_IN_COURSE";
      } else {
         return opensOnClick ? "STARTED" : "UNAVAILABLE";
      }
   }

   public static String nextTask(MentorApi.Next next, String key, String title) {
      if (next != null && next != MentorApi.Next.FAILED && (next == MentorApi.Next.NOTHING || key != null)) {
         ObjectNode root = MAPPER.createObjectNode().put("code", "OK");
         if (next == MentorApi.Next.NOTHING) {
            root.putNull("next");
         } else {
            root.putObject("next").put("key", key).put("title", title).put("state", next == MentorApi.Next.OPEN ? "open" : "locked");
         }

         return render(root);
      } else {
         return refusal("UNAVAILABLE");
      }
   }

   public static String nextTaskRefusal(String key, boolean inTree) {
      return key != null && !key.isBlank() && inTree ? null : "NOT_IN_COURSE";
   }

   public static String openNextRefusal(String key, boolean validating, String currentKey, boolean inTree) {
      if (validating) {
         return "BUSY";
      } else if (key != null && key.equals(currentKey)) {
         return inTree ? null : "NOT_IN_COURSE";
      } else {
         return "NO_TASK";
      }
   }

   public static String limit(MentorApi.Limit limit) {
      return render(MAPPER.createObjectNode().put("code", "LIMIT").put("reason", limit.reason()).put("retryAfter", limit.retryAfter()));
   }

   public static JsonNode body(String text) {
      if (text != null && !text.isBlank()) {
         try {
            JsonNode node = MAPPER.readTree(text);
            return (JsonNode)(node != null && node.isObject() ? node : MAPPER.createObjectNode());
         } catch (JsonProcessingException notJson) {
            return MAPPER.createObjectNode();
         }
      } else {
         return MAPPER.createObjectNode();
      }
   }

   public static Path insideProject(String base, String requested) {
      if (base != null && requested != null && !requested.isBlank()) {
         try {
            Path root = Path.of(base).toAbsolutePath().normalize();
            Path asked = Path.of(requested.replace('\\', '/'));
            Path file = (asked.isAbsolute() ? asked : root.resolve(asked)).normalize();
            return file.startsWith(root) && !file.equals(root) ? file : null;
         } catch (RuntimeException badPath) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static int[] lines(int from, int to, int lineCount) {
      int last = to <= 0 ? from : to;
      return from >= 1 && last >= from && last <= Math.max(lineCount, 1) ? new int[]{from, last} : null;
   }

   public static boolean hides(int regionStart, int regionEnd, int start, int end) {
      return regionStart < Math.max(end, start + 1) && regionEnd > start;
   }

   public static String note(String text) {
      if (text == null) {
         return null;
      } else {
         String clean = RunRecord.wellFormed(text).replaceAll("\\p{Cntrl}", " ").strip();
         if (clean.isEmpty()) {
            return null;
         } else {
            return clean.length() > 300 ? RunRecord.wellFormed(clean.substring(0, 300)) : clean;
         }
      }
   }

   public static String ok() {
      return refusal("OK");
   }

   public static String relative(String base, String path) {
      if (path == null) {
         return null;
      }

      String normalized = path.replace('\\', '/');
      String root = base == null ? null : base.replace('\\', '/');
      if (root != null && normalized.startsWith(root + "/")) {
         return normalized.substring(root.length() + 1);
      }

      int slash = normalized.lastIndexOf(47);
      return slash < 0 ? normalized : normalized.substring(slash + 1);
   }

   static String render(ObjectNode node) {
      try {
         return MAPPER.writeValueAsString(node);
      } catch (JsonProcessingException e) {
         throw new IllegalStateException(e);
      }
   }

   public record FocusView(String activeFile, int caretLine, String selectionText, int selectionFrom, int selectionTo) {
   }

   public enum Gate {
      PASS(200, "OK"),
      BROWSER(403, "FORBIDDEN"),
      NOT_LOCAL(403, "FORBIDDEN"),
      OFF(403, "FORBIDDEN"),
      UNAUTHORIZED(401, "UNAUTHORIZED");

      public final int status;
      public final String code;

      Gate(int status, String code) {
         this.status = status;
         this.code = code;
      }
   }

   public record Limit(String reason, long retryAfter) {
   }

   public enum Next {
      OPEN,
      LOCKED,
      NOTHING,
      FAILED;
   }

   public enum OpenTask {
      NOT_IN_COURSE,
      BUSY,
      CURRENT,
      OPEN,
      UNAVAILABLE,
      ASK_SERVER;
   }

   public record TaskView(String key, String title, String dir, List<String> buttons) {
   }

   public record TerminalView(Boolean frameActive, Boolean toolWindowVisible, Boolean toolWindowFocused) {
      public static final MentorApi.TerminalView UNKNOWN = new MentorApi.TerminalView(null, null, null);
   }
}
