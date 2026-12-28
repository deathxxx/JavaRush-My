package com.homework.plugin.mentor;

import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.shared.SharedFiles;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class MentorTaskFolder {
   public static final String LAYOUT = "tasks";
   static final int LIMIT = 200;

   private MentorTaskFolder() {
   }

   static Path studentDir(Path home, String sharedDirectory, String userId) {
      String id = MentorCheckFile.safeName(userId);
      return id == null ? null : home.resolve(sharedDirectory).resolve("ide").resolve("tasks").resolve(id);
   }

   static Path fileFor(Path home, String sharedDirectory, String userId, String taskKey, String name) {
      Path student = studentDir(home, sharedDirectory, userId);
      String task = MentorCheckFile.safeName(taskKey);
      return student != null && task != null ? student.resolve(task).resolve(name) : null;
   }

   static Path fileFor(CheckRecord.Owner owner, String taskKey, String name) {
      return owner == null ? null : fileFor(Path.of(System.getProperty("user.home")), SharedFiles.directoryName(), owner.userId(), taskKey, name);
   }

   static CheckRecord.Owner owner(Logger log) {
      try {
         MeProfile profile = ((PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class)).getMeProfile();
         return profile == null ? null : owner(profile.id, profile.contentLanguage == null ? null : profile.contentLanguage.name());
      } catch (RuntimeException | LinkageError e) {
         log.log(Level.INFO, "Mentor task folder: no student profile", e);
         return null;
      }
   }

   static CheckRecord.Owner owner(Integer id, String contentLanguage) {
      return id == null ? null : new CheckRecord.Owner(String.valueOf(id), "UNKNOWN".equals(contentLanguage) ? null : contentLanguage);
   }

   static void writeBoth(Path byKind, Path inFolder, Supplier<String> json, Logger log) {
      if (byKind != null || inFolder != null) {
         String text;
         try {
            text = json.get();
         } catch (RuntimeException e) {
            log.log(Level.INFO, "Mentor file " + (byKind != null ? byKind : inFolder) + " is not written: " + e);
            return;
         }

         if (byKind != null) {
            try {
               MentorCheckFile.writeAtomically(byKind, text);
            } catch (IOException | RuntimeException e) {
               log.log(Level.INFO, "Mentor file " + byKind + " is not written: " + e);
            }
         }

         if (inFolder != null) {
            try {
               write(inFolder, text, log);
            } catch (IOException | RuntimeException e) {
               log.log(Level.INFO, "Mentor file " + inFolder + " is not written: " + e);
            }
         }
      }
   }

   static void write(Path target, String text, Logger log) throws IOException {
      Path task = target.getParent();
      boolean fresh = !Files.isDirectory(task);
      MentorCheckFile.writeAtomically(target, text);
      if (fresh) {
         prune(task.getParent(), task, 200, log);
      }
   }

   static void prune(Path student, Path keep, int limit, Logger log) {
      List<MentorTaskFolder.Folder> folders = new ArrayList<>();

      try (DirectoryStream<Path> children = Files.newDirectoryStream(student)) {
         for (Path child : children) {
            if (Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
               folders.add(new MentorTaskFolder.Folder(child, Files.getLastModifiedTime(child, LinkOption.NOFOLLOW_LINKS).toMillis()));
            }
         }
      } catch (IOException | RuntimeException e) {
         log.log(Level.INFO, "Mentor task folders of " + student + " are not counted: " + e);
         return;
      }

      for (Path stale : excess(folders, keep, limit)) {
         deleteFolder(stale, log);
      }
   }

   static List<Path> excess(List<MentorTaskFolder.Folder> folders, Path keep, int limit) {
      List<MentorTaskFolder.Folder> others = new ArrayList<>();

      for (MentorTaskFolder.Folder folder : folders) {
         if (!folder.path().equals(keep)) {
            others.add(folder);
         }
      }

      others.sort(Comparator.comparingLong(MentorTaskFolder.Folder::modified).reversed());
      int survivors = Math.max(0, limit - 1);
      List<Path> stale = new ArrayList<>();

      for (int i = survivors; i < others.size(); i++) {
         stale.add(others.get(i).path());
      }

      return stale;
   }

   static void deleteFolder(Path folder, Logger log) {
      try {
         try (DirectoryStream<Path> files = Files.newDirectoryStream(folder)) {
            for (Path file : files) {
               if (!Files.isDirectory(file, LinkOption.NOFOLLOW_LINKS)) {
                  Files.deleteIfExists(file);
               }
            }
         }

         Files.deleteIfExists(folder);
      } catch (IOException | RuntimeException e) {
         log.log(Level.INFO, "Mentor task folder " + folder + " is not removed: " + e);
      }
   }

   record Folder(Path path, long modified) {
   }
}
