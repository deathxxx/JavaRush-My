package com.homework.plugin.service.shared;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;
import java.util.Map.Entry;

public final class SharedSettings {
   public static final String SCHEMA_VERSION = "schemaVersion";
   public static final String API_URL = "apiUrl";
   public static final String USER_ID = "userId";
   public static final String USER_NAME = "userName";
   public static final String SECRET_KEY = "secretKey";
   public static final String JSESSION_ID = "jsessionId";
   public static final String CURRENT_PROFESSION = "currentProfession";
   public static final String CONTENT_LANGUAGE = "contentLanguage";
   public static final String CURRENT_TASK_KEY = "currentTaskKey";
   public static final String CURRENT_TASK_DIR = "currentTaskDir";
   public static final String PROJECT_ROOT = "projectRoot";
   public static final String CLAUDE_PROFESSION = "claudeProfession";
   public static final String CLAUDE_CONTENT_LANGUAGE = "claudeContentLanguage";

   private SharedSettings() {
   }

   public static boolean isBlank(JsonNode node) {
      return node != null && !node.isNull() && !node.isMissingNode() ? node.isTextual() && node.textValue().trim().isEmpty() : true;
   }

   public static String get(ObjectNode settings, String field) {
      if (settings == null) {
         return null;
      } else {
         JsonNode node = settings.get(field);
         if (isBlank(node)) {
            return null;
         } else {
            return node.isTextual() ? node.textValue().trim() : node.asText();
         }
      }
   }

   public static void applyPatch(ObjectNode settings, Map<String, String> changes) {
      for (Entry<String, String> change : changes.entrySet()) {
         String key = change.getKey();
         String value = change.getValue();
         if (value == null) {
            settings.remove(key);
         } else if ("userId".equals(key) && isNumeric(value)) {
            settings.put(key, Long.parseLong(value));
         } else {
            settings.put(key, value);
         }
      }
   }

   private static boolean isNumeric(String value) {
      if (!value.isEmpty() && value.length() <= 18) {
         for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static void normalizeVersion(ObjectNode settings) {
      SchemaVersion inFile = SchemaVersion.parse(settings.get("schemaVersion"));
      SchemaVersion result = inFile != null && inFile.compareTo(SchemaVersion.CURRENT) > 0 ? inFile : SchemaVersion.CURRENT;
      settings.put("schemaVersion", result.canonical());
   }

   public static boolean isFromFuture(ObjectNode settings) {
      SchemaVersion inFile = SchemaVersion.parse(settings.get("schemaVersion"));
      return inFile != null && inFile.isMajorAheadOf(SchemaVersion.CURRENT);
   }
}
