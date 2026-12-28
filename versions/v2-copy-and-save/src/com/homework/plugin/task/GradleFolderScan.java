package com.homework.plugin.task;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class GradleFolderScan {
   private static final String COURSE = "java2026";

   private GradleFolderScan() {
   }

   public static Set<String> managed(Path src) throws IOException {
      Set<String> found = new TreeSet<>();

      for (Path language : directories(src, true)) {
         for (Path brand : directories(language, false)) {
            Path course = brand.resolve("java2026");

            for (Path level : directories(course, false)) {
               for (Path task : directories(level, false)) {
                  String relative = language.getFileName() + "/" + brand.getFileName() + "/java2026/" + level.getFileName() + "/" + task.getFileName();
                  if (Java2026Gradle.autoManagedFolder(relative) && Java2026Gradle.isGradleRoot(names(task))) {
                     found.add(relative);
                  }
               }
            }
         }
      }

      return Collections.unmodifiableSet(found);
   }

   private static List<Path> directories(Path folder, boolean strict) throws IOException {
      List<Path> children = new ArrayList<>();
      if (!strict && !Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)) {
         return children;
      }

      try {
         try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path child : stream) {
               if (Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
                  children.add(child);
               }
            }
         }

         return children;
      } catch (IOException | RuntimeException e) {
         if (strict) {
            throw e instanceof IOException io ? io : new IOException(e);
         } else {
            return List.of();
         }
      }
   }

   private static List<String> names(Path folder) {
      List<String> names = new ArrayList<>();

      try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
         for (Path child : stream) {
            names.add(String.valueOf(child.getFileName()));
         }

         return names;
      } catch (IOException | RuntimeException e) {
         return List.of();
      }
   }
}
