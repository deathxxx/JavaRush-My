package com.homework.plugin.service.lang;

import com.homework.plugin.task.PartsByStatus;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class PartFolderWrite {
   private PartFolderWrite() {
   }

   public static Long savedAtMillis(Date updatedTime) {
      return updatedTime == null ? null : updatedTime.getTime();
   }

   public static boolean offersServerCode(PartsByStatus.Kind kind, PartFolderWrite.Outcome outcome) {
      return outcome != null && offersServerCodeOn(kind, outcome.stale());
   }

   public static boolean offersServerCodeOn(PartsByStatus.Kind kind, List<Path> stale) {
      return kind == PartsByStatus.Kind.FILL_MISSING && !stale.isEmpty();
   }

   public static String offerKey(String normalizedKey) {
      return "part.stale." + normalizedKey;
   }

   public static PartFolderWrite.Outcome writeMissing(List<PartFolderWrite.Incoming> files, Long savedAtMillis, Consumer<Path> afterWrite) {
      List<Path> created = new ArrayList<>();
      List<Path> differing = new ArrayList<>();
      List<Path> stale = new ArrayList<>();
      IOException failure = null;

      for (PartFolderWrite.Incoming file : files) {
         Path target = file.target();

         try {
            if (Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) {
               Files.createDirectories(target.getParent());

               try {
                  Files.write(target, file.content(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
               } catch (FileAlreadyExistsException raced) {
                  continue;
               }

               created.add(target);
               afterWrite.accept(target);
            } else {
               if (!Files.isRegularFile(target)) {
                  throw new IOException(target + " is not a regular file, or cannot tell whether it exists");
               }

               if (!Arrays.equals(Files.readAllBytes(target), file.content())) {
                  differing.add(target);
                  if (savedAtMillis != null && Files.getLastModifiedTime(target).toMillis() < savedAtMillis) {
                     stale.add(target);
                  }
               }
            }
         } catch (IOException e) {
            if (failure == null) {
               failure = e;
            }
         }
      }

      return new PartFolderWrite.Outcome(failure == null, List.copyOf(created), List.copyOf(differing), List.copyOf(stale), failure);
   }

   public static PartFolderWrite.Taken takeServerCode(List<PartFolderWrite.Incoming> files, Path srcRoot, Path backup, Consumer<Path> afterWrite) {
      Path root = srcRoot.toAbsolutePath().normalize();

      for (PartFolderWrite.Incoming file : files) {
         if (!file.target().toAbsolutePath().normalize().startsWith(root)) {
            return new PartFolderWrite.Taken(null, List.of(), new IOException(file.target() + " is outside " + srcRoot));
         }
      }

      List<PartFolderWrite.Incoming> replace = new ArrayList<>();

      try {
         for (PartFolderWrite.Incoming file : files) {
            Path target = file.target();
            if (Files.isRegularFile(target) && !Arrays.equals(Files.readAllBytes(target), file.content())) {
               replace.add(file);
            }
         }
      } catch (IOException e) {
         return new PartFolderWrite.Taken(null, List.of(), e);
      }

      if (replace.isEmpty()) {
         return new PartFolderWrite.Taken(null, List.of(), null);
      }

      try {
         for (PartFolderWrite.Incoming file : replace) {
            if (!file.resource()) {
               Path copy = backup.resolve(srcRoot.relativize(file.target()).toString());
               Files.createDirectories(copy.getParent());
               Files.copy(file.target(), copy, StandardCopyOption.COPY_ATTRIBUTES);
            }
         }
      } catch (IOException | IllegalArgumentException e) {
         return new PartFolderWrite.Taken(null, List.of(), e instanceof IOException io ? io : new IOException(e));
      }

      List<Path> replaced = new ArrayList<>();

      for (PartFolderWrite.Incoming file : replace) {
         try {
            Files.write(file.target(), file.content(), StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            replaced.add(file.target());
            afterWrite.accept(file.target());
         } catch (IOException e) {
            return new PartFolderWrite.Taken(backup, List.copyOf(replaced), e);
         }
      }

      return new PartFolderWrite.Taken(backup, List.copyOf(replaced), null);
   }

   public static PartFolderWrite.Saved saveBeforeOverwrite(List<PartFolderWrite.Incoming> files, Path srcRoot, Path backup, Long savedAtMillis) {
      Path root = srcRoot.toAbsolutePath().normalize();
      List<Path> copied = new ArrayList<>();
      Set<Path> seen = new HashSet<>();
      boolean unsent = false;

      try {
         for (PartFolderWrite.Incoming file : files) {
            Path target = file.target();
            Path absolute = target.toAbsolutePath().normalize();
            if (!file.resource() && seen.add(absolute) && Files.isRegularFile(target)) {
               byte[] current;
               try {
                  current = Files.readAllBytes(target);
               } catch (IOException unreadable) {
                  continue;
               }

               if (!Arrays.equals(current, file.content())) {
                  if (!absolute.startsWith(root)) {
                     throw new IOException(target + " is outside " + srcRoot);
                  }

                  Path copy = backup.resolve(root.relativize(absolute).toString());
                  Files.createDirectories(copy.getParent());

                  try {
                     Files.write(copy, current, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                  } catch (FileAlreadyExistsException twin) {
                     continue;
                  }

                  FileTime modified = Files.getLastModifiedTime(target);
                  Files.setLastModifiedTime(copy, modified);
                  copied.add(target);
                  unsent |= savedAtMillis == null || modified.toMillis() > savedAtMillis;
               }
            }
         }
      } catch (IOException | RuntimeException e) {
         return new PartFolderWrite.Saved(copied.isEmpty() ? null : backup, List.copyOf(copied), unsent, e instanceof IOException io ? io : new IOException(e));
      }

      return new PartFolderWrite.Saved(copied.isEmpty() ? null : backup, List.copyOf(copied), unsent, null);
   }

   public static Path backupFolder(Path projectRoot, String partKey, Instant now) {
      String stamp = now.toString().replace(':', '-').replace('.', '-');
      return projectRoot.resolve(".backups").resolve(partKey + "-" + stamp);
   }

   public record Incoming(Path target, byte[] content, boolean resource) {
      public Incoming(Path target, byte[] content) {
         this(target, content, false);
      }
   }

   public record Outcome(boolean complete, List<Path> created, List<Path> differing, List<Path> stale, IOException failure) {
   }

   public record Saved(Path backup, List<Path> copied, boolean unsent, IOException failure) {
   }

   public record Taken(Path backup, List<Path> replaced, IOException failure) {
   }
}
