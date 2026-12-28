package com.homework.plugin.task;

import com.homework.plugin.client.dto.user.ProfessionInfo;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;

public final class GameEngine {
   public static final String JAR_NAME = "game-engine.jar";
   public static final String DOWNLOAD_PATH = "/downloads/ide/desktop-game-engine.jar";
   static final String GAME_CLASS = "/engine/cell/Game.class";

   private GameEngine() {
   }

   public static boolean isNeeded(String professionName) {
      if (professionName != null && !ProfessionInfo.UNKNOWN.name().equals(professionName) && !ProfessionInfo.JAVA_FULLSTACK.name().equals(professionName)) {
         for (ProfessionInfo course : GamesSection.COURSES) {
            if (course.name().equals(professionName)) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public static String rootUrl(String jarPath) {
      return "jar://" + jarPath.replace('\\', '/') + "!/";
   }

   public static boolean hasRoot(List<String> classUrls, String ourUrl) {
      if (classUrls != null && ourUrl != null) {
         for (String url : classUrls) {
            if (ourUrl.equalsIgnoreCase(url)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static GameEngine.Action action(List<String> classUrls, String ourUrl, boolean fileOnDisk) {
      if (!fileOnDisk) {
         return GameEngine.Action.DOWNLOAD;
      } else {
         return hasRoot(classUrls, ourUrl) ? GameEngine.Action.NONE : GameEngine.Action.ADD_ROOT;
      }
   }

   public static boolean isUsableJar(Path file) {
      if (file != null && Files.isRegularFile(file)) {
         try (ZipFile zip = new ZipFile(file.toFile())) {
            return zip.stream().anyMatch(entry -> !entry.isDirectory() && entry.getName().endsWith("/engine/cell/Game.class"));
         } catch (IOException | RuntimeException e) {
            return false;
         }
      } else {
         return false;
      }
   }

   public enum Action {
      NONE,
      ADD_ROOT,
      DOWNLOAD;
   }
}
