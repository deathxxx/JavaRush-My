package com.homework.plugin.service.lang;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ReplaceFile {
   static final long STALE_MILLIS = 86400000L;
   static final int ATTEMPTS = 3;

   private ReplaceFile() {
   }

   public static void withBytes(Path target, byte[] bytes) throws IOException {
      write(target, out -> out.write(bytes), ReplaceFile.Mover.ATOMIC);
   }

   public static void withFile(Path target, Path source) throws IOException {
      write(target, out -> {
         try (InputStream in = Files.newInputStream(source)) {
            in.transferTo(out);
         }
      }, ReplaceFile.Mover.ATOMIC);
   }

   static void write(Path target, ReplaceFile.Content content, ReplaceFile.Mover mover) throws IOException {
      Path parent = target.toAbsolutePath().getParent();
      Files.createDirectories(parent);
      Path temp = parent.resolve(".jr-write-" + UUID.randomUUID());
      IOException thrown = null;

      try {
         try (OutputStream out = Files.newOutputStream(temp, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            content.writeTo(out);
         }

         moveWithRetry(temp, target, mover);
      } catch (IOException e) {
         thrown = e;
         throw e;
      } finally {
         try {
            Files.deleteIfExists(temp);
         } catch (IOException notRemoved) {
            if (thrown != null) {
               thrown.addSuppressed(notRemoved);
            }
         }
      }
   }

   private static void moveWithRetry(Path temp, Path target, ReplaceFile.Mover mover) throws IOException {
      IOException last = null;

      for (int attempt = 1; attempt <= 3; attempt++) {
         try {
            mover.move(temp, target);
            return;
         } catch (AtomicMoveNotSupportedException noAtomic) {
            throw noAtomic;
         } catch (NoSuchFileException gone) {
            throw gone;
         } catch (FileSystemException held) {
            if (Files.isDirectory(target)) {
               throw held;
            }

            last = held;
            if (attempt < 3) {
               sleep(100L * attempt);
            }
         }
      }

      if (!Files.isRegularFile(target)) {
         throw last;
      } else {
         throw new ReplaceFile.Busy(target, last);
      }
   }

   private static void sleep(long millis) {
      try {
         Thread.sleep(millis);
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
      }
   }

   public static void sweep(Path dir, long nowMillis, Logger log) {
      if (Files.isDirectory(dir)) {
         try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, ".jr-write-*")) {
            for (Path file : files) {
               try {
                  if (Files.isRegularFile(file) && nowMillis - Files.getLastModifiedTime(file).toMillis() >= 86400000L) {
                     Files.deleteIfExists(file);
                  }
               } catch (IOException | RuntimeException e) {
                  log.log(Level.INFO, "write temporary " + file.getFileName() + " is not removed: " + e);
               }
            }
         } catch (IOException | RuntimeException e) {
            log.log(Level.INFO, "write temporaries of " + dir + " are not swept: " + e);
         }
      }
   }

   public static final class Busy extends IOException {
      Busy(Path target, IOException cause) {
         super(target + " is held by another program", cause);
      }
   }

   @FunctionalInterface
   interface Content {
      void writeTo(OutputStream var1) throws IOException;
   }

   @FunctionalInterface
   interface Mover {
      ReplaceFile.Mover ATOMIC = (from, to) -> Files.move(from, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);

      void move(Path var1, Path var2) throws IOException;
   }
}
