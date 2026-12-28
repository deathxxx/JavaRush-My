package com.homework.plugin.task;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

public final class NodeScripts {
   public static final String START = "npm start";
   public static final String DEV = "npm run dev";
   public static final String PACKAGE_FILE = "package.json";
   private static final ObjectMapper JSON = new ObjectMapper();

   private NodeScripts() {
   }

   public static boolean asksScripts(TaskProfile.Run run) {
      return run != null && run.kind() == TaskProfile.RunKind.COURSE_COMMAND && "npm start".equals(run.command());
   }

   public static TaskProfile.Run runFor(TaskProfile.Run run, String packageJson, String taskJson) {
      return asksScripts(run) && isPage(packageJson, taskJson) ? new TaskProfile.Run(run.kind(), "npm run dev", List.of(), run.workDir(), run.ides()) : run;
   }

   static boolean isPage(String packageJson, String taskJson) {
      String asked = PhpServe.field(taskJson, "run");
      if ("dev".equals(asked)) {
         return true;
      } else {
         return "start".equals(asked) ? false : !hasScript(packageJson, "start") && hasScript(packageJson, "dev");
      }
   }

   private static boolean hasScript(String packageJson, String name) {
      if (packageJson != null && !packageJson.isBlank()) {
         try {
            JsonNode script = JSON.readTree(packageJson.startsWith("\ufeff") ? packageJson.substring(1) : packageJson).path("scripts").path(name);
            return script.isTextual() && !script.asText().isBlank();
         } catch (Exception broken) {
            return false;
         }
      } else {
         return false;
      }
   }
}
