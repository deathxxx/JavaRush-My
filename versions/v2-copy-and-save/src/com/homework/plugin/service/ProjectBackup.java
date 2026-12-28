package com.homework.plugin.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public final class ProjectBackup {
   public static final String MARK = ".backup-";
   static final int ATTEMPTS = 3;
   static final long PAUSE_MILLIS = 250L;
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
   private static final Pattern COPY_NAME = Pattern.compile(".+" + Pattern.quote(".backup-") + "\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}(-\\d+)?");

   private ProjectBackup() {
   }

   static String stamp(LocalDateTime now) {
      return STAMP.format(now);
   }

   public static String copyName(String folderName, LocalDateTime now) {
      return folderName + ".backup-" + stamp(now);
   }

   public static boolean isCopyName(String name) {
      return name != null && COPY_NAME.matcher(name).matches();
   }

   public static boolean inCopy(String path) {
      if (path != null && !path.isBlank()) {
         for (String segment : path.split("[/\\\\]")) {
            if (isCopyName(segment)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static Path copyOf(Path folder, LocalDateTime now, Predicate<Path> taken) {
      return free(folder.resolveSibling(copyName(folder.getFileName().toString(), now)), taken);
   }

   private static Path free(Path wanted, Predicate<Path> taken) {
      Path candidate = wanted;

      for (int n = 2; taken.test(candidate); n++) {
         candidate = wanted.resolveSibling(wanted.getFileName() + "-" + n);
      }

      return candidate;
   }

   public static ProjectBackup.Moved moveAside(Path folder, LocalDateTime now) {
      return moveAside(folder, now, (x$0, x$1) -> Files.move(x$0, x$1), Thread::sleep);
   }

   static ProjectBackup.Moved moveAside(Path folder, LocalDateTime now, ProjectBackup.Mover mover, ProjectBackup.Pause pause) {
      if (Files.notExists(folder)) {
         return new ProjectBackup.Moved(ProjectBackup.Status.ABSENT, folder, null, null);
      }

      IOException last = null;

      for (int attempt = 1; attempt <= 3; attempt++) {
         Path to = copyOf(folder, now, x$0 -> Files.exists(x$0));

         try {
            mover.move(folder, to);
            return new ProjectBackup.Moved(ProjectBackup.Status.MOVED, folder, to, null);
         } catch (IOException e) {
            last = e;
         } catch (RuntimeException e) {
            last = new IOException(e);
         }

         if (attempt < 3) {
            try {
               pause.sleep(250L);
            } catch (InterruptedException e) {
               Thread.currentThread().interrupt();
               break;
            }
         }
      }

      return new ProjectBackup.Moved(ProjectBackup.Status.FAILED, folder, null, last);
   }

   public record Moved(ProjectBackup.Status status, Path from, Path to, IOException failure) {
   }

   @FunctionalInterface
   interface Mover {
      void move(Path var1, Path var2) throws IOException;
   }

   @FunctionalInterface
   interface Pause {
      void sleep(long var1) throws InterruptedException;
   }

   public enum Status {
      MOVED,
      ABSENT,
      FAILED;
   }
}
