package com.homework.plugin.mentor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.homework.plugin.service.shared.SharedFiles;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class MentorDetailsFile {
   public static final String NAME = "details.json";
   public static final int SCHEMA = 1;
   private static final ObjectMapper MAPPER = new ObjectMapper();

   private MentorDetailsFile() {
   }

   static MentorDetailsFile.Action decide(int status, JsonNode body, boolean hasContent, boolean locked) {
      if (status != 200 || body == null || !body.isObject()) {
         return MentorDetailsFile.Action.KEEP;
      } else if (hasContent) {
         return MentorDetailsFile.Action.WRITE;
      } else {
         return locked ? MentorDetailsFile.Action.DELETE : MentorDetailsFile.Action.KEEP;
      }
   }

   static String render(String taskKey, CheckRecord.Owner owner, Instant fetchedAt, int status, CheckRecord.Plugin plugin, JsonNode response) {
      ObjectNode root = MAPPER.createObjectNode();
      root.put("schema", 1);
      root.put("kind", "details");
      root.put("taskKey", taskKey);
      CheckRecord.putOwner(root, owner);
      root.put("fetchedAt", CheckRecord.stamp(fetchedAt));
      root.put("httpStatus", status);
      CheckRecord.putPlugin(root, plugin);
      root.set("response", response);
      return CheckRecord.pretty(root);
   }

   public static void record(String taskKey, int status, String body, boolean hasContent, boolean locked, Logger log) {
      try {
         if (!MentorCheckFile.enabled(System.getProperty("javarush.plugin.mentor-files"))) {
            return;
         }

         JsonNode response = status == 200 ? CheckRecord.parse(body) : null;
         MentorDetailsFile.Action action = decide(status, response, hasContent, locked);
         if (action == MentorDetailsFile.Action.KEEP) {
            return;
         }

         CheckRecord.Owner owner = MentorTaskFolder.owner(log);
         Path file = MentorTaskFolder.fileFor(owner, taskKey, "details.json");
         if (file == null) {
            return;
         }

         if (action == MentorDetailsFile.Action.DELETE) {
            Files.deleteIfExists(file);
            return;
         }

         MentorTaskFolder.write(file, render(taskKey, owner, Instant.now(), status, MentorCheckFile.plugin(), response), log);
      } catch (IOException | RuntimeException | LinkageError e) {
         log.log(Level.INFO, "Mentor details file is not written for " + taskKey + ": " + e);
      }
   }

   public static void forgetAll(String userId, Logger log) {
      try {
         forgetAll(MentorTaskFolder.studentDir(Path.of(System.getProperty("user.home")), SharedFiles.directoryName(), userId), log);
      } catch (RuntimeException | LinkageError e) {
         log.log(Level.INFO, "Mentor details files are not removed: " + e);
      }
   }

   static void forgetAll(Path student, Logger log) {
      if (student != null && Files.isDirectory(student, LinkOption.NOFOLLOW_LINKS)) {
         try (DirectoryStream<Path> folders = Files.newDirectoryStream(student)) {
            for (Path folder : folders) {
               if (Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)) {
                  Files.deleteIfExists(folder.resolve("details.json"));
               }
            }
         } catch (IOException | RuntimeException e) {
            log.log(Level.INFO, "Mentor details files of " + student + " are not removed: " + e);
         }
      }
   }

   enum Action {
      WRITE,
      DELETE,
      KEEP;
   }
}
