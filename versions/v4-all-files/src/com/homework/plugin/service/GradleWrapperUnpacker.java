package com.homework.plugin.service;

import com.homework.plugin.task.GradleWrapperFiles;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class GradleWrapperUnpacker {
   private GradleWrapperUnpacker() {
   }

   public static GradleWrapperUnpacker.Result lay(Path folder, InputStream archive) throws IOException {
      Set<String> wanted = new LinkedHashSet<>(GradleWrapperFiles.missing(presentIn(folder)));
      List<String> written = new ArrayList<>();
      List<String> problems = new ArrayList<>();
      if (!wanted.isEmpty()) {
         try (ZipInputStream zip = new ZipInputStream(archive)) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
               if (!entry.isDirectory() && wanted.remove(entry.getName())) {
                  try {
                     if (layOne(folder, entry.getName(), zip, problems)) {
                        written.add(entry.getName());
                     }
                  } catch (IOException e) {
                     problems.add(entry.getName() + ": " + e);
                  }
               }
            }
         }
      }

      return new GradleWrapperUnpacker.Result(written, problems, GradleWrapperFiles.missing(presentIn(folder)));
   }

   static Set<String> presentIn(Path folder) {
      Set<String> present = new HashSet<>();

      for (String entry : GradleWrapperFiles.ENTRIES) {
         if (isPresent(folder.resolve(entry))) {
            present.add(entry);
         }
      }

      return present;
   }

   private static boolean isPresent(Path file) {
      BasicFileAttributes attributes;
      try {
         attributes = Files.readAttributes(file, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      } catch (NoSuchFileException e) {
         return false;
      } catch (IOException e) {
         return true;
      }

      return GradleWrapperFiles.present(true, attributes.isRegularFile(), attributes.size());
   }

   private static boolean layOne(Path folder, String entryName, InputStream data, List<String> problems) throws IOException {
      Path target = folder.resolve(entryName);
      Path parent = target.getParent();
      createInside(folder, parent);
      Path temp = parent.resolve("." + target.getFileName() + "." + Long.toUnsignedString(ThreadLocalRandom.current().nextLong(), 36) + ".tmp");

      try {
         try (OutputStream out = Files.newOutputStream(temp, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            data.transferTo(out);
         }

         if (ExecutableFiles.shouldBeExecutable(target.getFileName().toString()) && !temp.toFile().setExecutable(true, false)) {
            problems.add(entryName + ": cannot set the executable bit");
         }

         if (isPresent(target)) {
            return false;
         }

         boolean replacingEmpty = Files.exists(target, LinkOption.NOFOLLOW_LINKS);

         try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException e) {
            if (replacingEmpty) {
               Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            } else {
               Files.move(temp, target);
            }
         }

         return true;
      } finally {
         try {
            Files.deleteIfExists(temp);
         } catch (IOException var19) {
         }
      }
   }

   private static void createInside(Path folder, Path dir) throws IOException {
      if (!dir.equals(folder)) {
         Path current = folder;

         for (Path name : folder.relativize(dir)) {
            current = current.resolve(name.toString());

            try {
               Files.createDirectory(current);
            } catch (FileAlreadyExistsException e) {
               if (!Files.isDirectory(current)) {
                  throw e;
               }
            }
         }
      }
   }

   public record Result(List<String> written, List<String> problems, List<String> missing) {
   }
}
