package com.homework.plugin.task;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collection;
import java.util.List;

public final class PhpServe {
   public static final int PORT = 8000;
   public static final String URL = "http://localhost:8000/";
   public static final String COMMAND = "php -S localhost:8000";
   public static final String TASK_FILE = "task.json";
   private static final ObjectMapper JSON = new ObjectMapper();

   private PhpServe() {
   }

   public static PhpServe.Mode mode(Collection<String> rootNames, String taskJson) {
      String run = field(taskJson, "run");
      if ("router".equals(run)) {
         return PhpServe.Mode.ROUTER;
      } else if ("phpunit".equals(run)) {
         return PhpServe.Mode.PHPUNIT;
      } else if ("cli".equals(run) && cliFile(taskJson) != null) {
         return PhpServe.Mode.CLI;
      } else if ("public".equals(run)) {
         return PhpServe.Mode.PUBLIC;
      } else if ("dir".equals(run)) {
         return PhpServe.Mode.DIR;
      } else {
         return rootNames != null && rootNames.contains("public") ? PhpServe.Mode.PUBLIC : PhpServe.Mode.DIR;
      }
   }

   public static List<String> step(PhpServe.Mode mode, String taskJson) {
      return switch (mode) {
         case DIR -> List.of("php", "-S", "localhost:8000");
         case PUBLIC -> List.of("php", "-S", "localhost:8000", "-t", "public");
         case ROUTER -> List.of("php", "-S", "localhost:8000", cliFile(taskJson) != null ? cliFile(taskJson) : "index.php");
         case PHPUNIT -> List.of("php", "vendor/bin/phpunit");
         case CLI -> List.of("php", cliFile(taskJson));
      };
   }

   public static List<String> step(PhpServe.Mode mode) {
      return step(mode, null);
   }

   public static boolean runsNothing(String taskJson) {
      return "none".equals(field(taskJson, "run"));
   }

   public static boolean vendorMissing(PhpServe.Mode mode, Collection<String> rootNames) {
      return mode == PhpServe.Mode.PHPUNIT && (rootNames == null || !rootNames.contains("vendor"));
   }

   static String cliFile(String taskJson) {
      String file = field(taskJson, "file");
      if (file != null && !file.isEmpty() && !file.startsWith("/") && !file.contains("\\") && !file.contains(":") && file.endsWith(".php")) {
         for (String segment : file.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
               return null;
            }
         }

         return file;
      } else {
         return null;
      }
   }

   public static boolean isServe(List<String> step) {
      return step != null && !step.isEmpty() && "php".equals(CourseCommands.programName(step.get(0))) && step.contains("-S");
   }

   public static boolean readsTaskFile(TaskProfile.Run run) {
      return run != null && run.kind() == TaskProfile.RunKind.COURSE_COMMAND && run.command() != null && isServe(CourseCommands.split(run.command()));
   }

   public static boolean isServeCommand(List<List<String>> steps) {
      return steps != null && !steps.isEmpty() && isServe(steps.get(steps.size() - 1));
   }

   public static boolean started(String output) {
      return output != null && output.contains("Development Server (http://localhost:8000) started");
   }

   static String field(String taskJson, String name) {
      if (taskJson != null && !taskJson.isBlank()) {
         try {
            JsonNode value = JSON.readTree(taskJson).get(name);
            return value != null && value.isTextual() ? value.asText().trim() : null;
         } catch (Exception broken) {
            return null;
         }
      } else {
         return null;
      }
   }

   public enum Mode {
      DIR,
      PUBLIC,
      ROUTER,
      PHPUNIT,
      CLI;
   }
}
