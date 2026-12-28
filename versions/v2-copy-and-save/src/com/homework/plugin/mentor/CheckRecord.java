package com.homework.plugin.mentor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.homework.plugin.service.lang.SentFile;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

public final class CheckRecord {
   public static final int SCHEMA = 1;
   public static final String REASON_NETWORK = "network";
   public static final String REASON_FILES_UNREADABLE = "files_unreadable";
   public static final String REASON_NOT_SENT = "not_sent";
   private static final ObjectMapper MAPPER = new ObjectMapper();

   private CheckRecord() {
   }

   public static String running(CheckRecord.Check check, List<SentFile> solution) {
      return render(check, "running", null, null, null, null, null, solution);
   }

   public static String answered(CheckRecord.Check check, List<SentFile> solution, Instant finishedAt, int status, String body) {
      JsonNode result = parse(body);
      String errorCode = errorCode(status, result);
      return render(check, state(status, result, errorCode), finishedAt, status, errorCode, result, null, solution);
   }

   public static String notAnswered(CheckRecord.Check check, List<SentFile> solution, Instant finishedAt, String reason) {
      return render(check, "refused", finishedAt, null, null, null, reason, solution);
   }

   static String state(int status, JsonNode result, String errorCode) {
      return status == 200 && result != null && result.isObject() && errorCode == null ? "done" : "refused";
   }

   static String errorCode(int status, JsonNode result) {
      if (result != null && result.isObject()) {
         JsonNode code = result.get(status == 200 ? "errorCode" : "code");
         if (code != null && !code.isNull()) {
            String text = code.asText();
            return text.isBlank() ? null : text;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   static JsonNode parse(String body) {
      if (body != null && !body.isBlank()) {
         try {
            return MAPPER.readTree(body);
         } catch (JsonProcessingException notJson) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static String render(
      CheckRecord.Check check, String state, Instant finishedAt, Integer status, String errorCode, JsonNode result, String reason, List<SentFile> solution
   ) {
      ObjectNode root = MAPPER.createObjectNode();
      root.put("schema", 1);
      root.put("kind", "check");
      root.put("taskKey", check.taskKey());
      putOwner(root, check.owner());
      root.put("state", state);
      root.put("startedBy", check.startedBy());
      root.put("startedAt", stamp(check.startedAt()));
      root.put("finishedAt", stamp(finishedAt));
      ArrayNode jobs = root.putArray("jobs");
      check.jobs().forEach(jobs::add);
      if (status == null) {
         root.putNull("http");
      } else {
         ObjectNode http = root.putObject("http");
         http.put("status", status);
         http.put("errorCode", errorCode);
      }

      root.set("result", result);
      root.put("reason", reason);
      ArrayNode files = root.putArray("solution");

      for (SentFile file : solution) {
         files.addObject().put("path", file.path()).put("sha256", file.sha256());
      }

      putPlugin(root, check.plugin());
      return pretty(root);
   }

   static void putOwner(ObjectNode root, CheckRecord.Owner owner) {
      String id = owner == null ? null : owner.userId();
      if (id == null) {
         root.putNull("userId");
      } else {
         try {
            root.put("userId", Long.parseLong(id.trim()));
         } catch (NumberFormatException notNumber) {
            root.put("userId", id);
         }
      }

      root.put("contentLanguage", owner == null ? null : owner.contentLanguage());
   }

   static void putPlugin(ObjectNode root, CheckRecord.Plugin plugin) {
      ObjectNode node = root.putObject("plugin");
      node.put("product", plugin.product());
      node.put("productVersion", plugin.productVersion());
      node.put("version", plugin.version());
      node.put("brand", plugin.brand());
   }

   static String pretty(ObjectNode root) {
      try {
         return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(root) + "\n";
      } catch (JsonProcessingException e) {
         throw new IllegalStateException(e);
      }
   }

   static String stamp(Instant instant) {
      return instant == null ? null : instant.truncatedTo(ChronoUnit.SECONDS).toString();
   }

   public record Check(String taskKey, Instant startedAt, List<String> jobs, CheckRecord.Plugin plugin, String startedBy, CheckRecord.Owner owner) {
      public Check(String taskKey, Instant startedAt, List<String> jobs, CheckRecord.Plugin plugin) {
         this(taskKey, startedAt, jobs, plugin, null, null);
      }
   }

   public record Owner(String userId, String contentLanguage) {
   }

   public record Plugin(String product, String productVersion, String version, String brand) {
   }
}
