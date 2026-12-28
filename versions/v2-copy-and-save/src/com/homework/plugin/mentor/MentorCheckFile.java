package com.homework.plugin.mentor;

import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginVersion;
import com.homework.plugin.service.lang.SentFile;
import com.homework.plugin.service.shared.SharedFiles;
import com.homework.plugin.task.Task;
import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ApplicationNamesInfo;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class MentorCheckFile {
   public static final String SWITCH = "javarush.plugin.mentor-files";
   private static final int MOVE_ATTEMPTS = 3;
   private static final long MOVE_PAUSE_MS = 50L;
   static final List<String> CHECK_JOBS = List.of("VALIDATE");
   static final long STALE_TEMPORARY_MS = 600000L;
   private static final String TEMP_PREFIX = ".check-";
   private final Path file;
   private final Path folderFile;
   private final String taskKey;
   private final Instant startedAt;
   private final CheckRecord.Plugin plugin;
   private final String startedBy;
   private final CheckRecord.Owner owner;
   private final Supplier<Instant> clock;
   private final Logger log;
   private List<String> jobs = CHECK_JOBS;
   private List<SentFile> solution = List.of();

   MentorCheckFile(Path file, String taskKey, Instant startedAt, CheckRecord.Plugin plugin, Supplier<Instant> clock, Logger log) {
      this(file, null, taskKey, startedAt, plugin, null, null, clock, log);
   }

   MentorCheckFile(
      Path file,
      Path folderFile,
      String taskKey,
      Instant startedAt,
      CheckRecord.Plugin plugin,
      String startedBy,
      CheckRecord.Owner owner,
      Supplier<Instant> clock,
      Logger log
   ) {
      this.file = file;
      this.folderFile = folderFile;
      this.taskKey = taskKey;
      this.startedAt = startedAt;
      this.plugin = plugin;
      this.startedBy = startedBy;
      this.owner = owner;
      this.clock = clock;
      this.log = log;
   }

   public static MentorCheckFile start(Task task, String startedBy, Logger log) {
      Instant now = Instant.now();
      String key = task == null ? null : task.getKey();
      if (!enabled(System.getProperty("javarush.plugin.mentor-files"))) {
         return new MentorCheckFile(null, key, now, null, Instant::now, log);
      }

      MentorCheckFile check;
      try {
         Path path = fileFor(Path.of(System.getProperty("user.home")), SharedFiles.directoryName(), key);
         CheckRecord.Owner owner = MentorTaskFolder.owner(log);
         check = new MentorCheckFile(path, MentorTaskFolder.fileFor(owner, key, "check.json"), key, now, plugin(), startedBy, owner, Instant::now, log);
      } catch (RuntimeException | LinkageError e) {
         log.log(Level.INFO, "Mentor check file is not written for " + key, e);
         return new MentorCheckFile(null, key, now, null, Instant::now, log);
      }

      try {
         check.pressed();
      } catch (RuntimeException | LinkageError e) {
         log.log(Level.INFO, "Mentor check file is not written for " + key, e);
      }

      return check;
   }

   static boolean enabled(String property) {
      return !"false".equalsIgnoreCase(property == null ? null : property.trim());
   }

   static Path fileFor(Path home, String sharedDirectory, String taskKey) {
      return fileFor(home, sharedDirectory, "check", taskKey);
   }

   static Path fileFor(Path home, String sharedDirectory, String kind, String taskKey) {
      String name = safeName(taskKey);
      return name == null ? null : home.resolve(sharedDirectory).resolve("ide").resolve(kind).resolve(name + ".json");
   }

   static CheckRecord.Plugin plugin() {
      return new CheckRecord.Plugin(
         ApplicationNamesInfo.getInstance().getFullProductName(),
         ApplicationInfo.getInstance().getFullVersion(),
         PluginVersion.current(),
         ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("product")
      );
   }

   static String safeName(String taskKey) {
      if (taskKey != null && !taskKey.isBlank()) {
         String name = taskKey.trim().replaceAll("[^A-Za-z0-9._-]", "_");
         return name.replace(".", "").isEmpty() ? null : name;
      } else {
         return null;
      }
   }

   synchronized void pressed() {
      this.write(() -> CheckRecord.running(this.check(), this.solution));
   }

   public synchronized void running(List<String> jobs, List<SentFile> sent) {
      try {
         this.jobs = jobs == null ? CHECK_JOBS : jobs.stream().filter(Objects::nonNull).toList();
         this.solution = sent == null ? List.of() : sent.stream().filter(Objects::nonNull).toList();
      } catch (RuntimeException e) {
         this.log.log(Level.INFO, "Mentor check file: the sent files are not taken: " + e);
      }

      this.write(() -> CheckRecord.running(this.check(), this.solution));
   }

   public synchronized void answered(int status, String body) {
      Instant finished = this.clock.get();
      this.write(() -> CheckRecord.answered(this.check(), this.solution, finished, status, body));
   }

   public synchronized void notAnswered(String reason) {
      Instant finished = this.clock.get();
      this.write(() -> CheckRecord.notAnswered(this.check(), this.solution, finished, reason));
   }

   private CheckRecord.Check check() {
      return new CheckRecord.Check(this.taskKey, this.startedAt, this.jobs, this.plugin, this.startedBy, this.owner);
   }

   private void write(Supplier<String> json) {
      MentorTaskFolder.writeBoth(this.file, this.folderFile, json, this.log);
   }

   static void writeAtomically(Path target, String text) throws IOException {
      Path dir = target.getParent();

      try {
         Files.createDirectories(dir, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
      } catch (UnsupportedOperationException windows) {
         Files.createDirectories(dir);
      }

      sweepStaleTemporaries(dir, System.currentTimeMillis());

      Path temp;
      try {
         temp = Files.createTempFile(dir, ".check-", ".tmp", PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
      } catch (UnsupportedOperationException windows) {
         temp = Files.createTempFile(dir, ".check-", ".tmp");
      }

      try {
         Files.writeString(temp, text, StandardCharsets.UTF_8);
         moveWithRetry(temp, target);
      } finally {
         Files.deleteIfExists(temp);
      }
   }

   static void sweepStaleTemporaries(Path dir, long now) {
      try (DirectoryStream<Path> temps = Files.newDirectoryStream(dir, ".check-*.tmp")) {
         for (Path temp : temps) {
            try {
               if (now - Files.getLastModifiedTime(temp).toMillis() > 600000L) {
                  Files.deleteIfExists(temp);
               }
            } catch (IOException var8) {
            }
         }
      } catch (IOException | RuntimeException var10) {
      }
   }

   private static void moveWithRetry(Path source, Path target) throws IOException {
      FileSystemException last = null;

      for (int attempt = 1; attempt <= 3; attempt++) {
         if (last != null) {
            pause();
         }

         try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return;
         } catch (AtomicMoveNotSupportedException | NoSuchFileException permanent) {
            throw permanent;
         } catch (FileSystemException busy) {
            last = busy;
            if (!Thread.currentThread().isInterrupted()) {
               continue;
            }
            break;
         }
      }

      throw last;
   }

   private static void pause() {
      try {
         Thread.sleep(50L);
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
      }
   }
}
