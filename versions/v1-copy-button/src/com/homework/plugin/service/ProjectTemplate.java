package com.homework.plugin.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class ProjectTemplate {
   public static final String SOURCES = "src";

   private ProjectTemplate() {
   }

   public static List<ProjectTemplate.Entry> read(ZipInputStream zip) throws IOException {
      List<ProjectTemplate.Entry> entries = new ArrayList<>();

      for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
         String name = entry.getName().replace('\\', '/');
         int slash = name.indexOf(47);
         String path = slash < 0 ? "" : trimSlashes(name.substring(slash + 1));
         if (!path.isEmpty()) {
            entries.add(new ProjectTemplate.Entry(path, entry.isDirectory() ? null : readAll(zip)));
         }
      }

      return entries;
   }

   public static ProjectTemplate.Place place(String path) {
      if (path == null) {
         return ProjectTemplate.Place.OUTSIDE;
      }

      String p = path.replace('\\', '/');
      if (!p.isBlank() && !p.startsWith("/") && !p.matches("^[A-Za-z]:.*")) {
         String[] segments = trimSlashes(p).split("/");

         for (String segment : segments) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
               return ProjectTemplate.Place.OUTSIDE;
            }
         }

         if (segments[0].toLowerCase(Locale.ROOT).equals("src")) {
            return segments.length == 1 ? ProjectTemplate.Place.SOURCES_ROOT : ProjectTemplate.Place.SOURCES;
         } else {
            return ProjectTemplate.Place.PROJECT;
         }
      } else {
         return ProjectTemplate.Place.OUTSIDE;
      }
   }

   public static List<ProjectTemplate.Entry> repairable(List<ProjectTemplate.Entry> template) {
      List<ProjectTemplate.Entry> kept = new ArrayList<>();

      for (ProjectTemplate.Entry entry : template) {
         ProjectTemplate.Place place = place(entry.path());
         if (place == ProjectTemplate.Place.PROJECT || place == ProjectTemplate.Place.SOURCES_ROOT && entry.directory()) {
            kept.add(entry);
         }
      }

      return kept;
   }

   public static ProjectTemplate.Repaired repair(Path folder, List<ProjectTemplate.Entry> template, Path copy) {
      Path root = folder.toAbsolutePath().normalize();
      List<ProjectTemplate.Entry> plan = repairable(template);
      List<ProjectTemplate.Entry> missing = new ArrayList<>();
      List<ProjectTemplate.Entry> differing = new ArrayList<>();
      IOException failure = null;

      try {
         Files.createDirectories(root);
      } catch (IOException | RuntimeException e) {
         return ProjectTemplate.Repaired.failed(e);
      }

      for (ProjectTemplate.Entry entry : plan) {
         try {
            Path target = root.resolve(entry.path()).normalize();
            if (!target.startsWith(root) || target.equals(root)) {
               failure = first(failure, new IOException(entry.path() + " is outside " + root));
            } else if (entry.directory()) {
               if (Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) {
                  Files.createDirectories(target);
               } else if (!Files.isDirectory(target)) {
                  failure = first(failure, new IOException(target + " is not a directory, left as it is"));
               }
            } else if (Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) {
               missing.add(entry);
            } else if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
               failure = first(failure, new IOException(target + " is not a regular file, left as it is"));
            } else {
               byte[] current = Files.readAllBytes(target);
               byte[] wanted = Arrays.equals(current, entry.content()) ? current : TemplateXml.repaired(entry.path(), entry.content(), current);
               if (!Arrays.equals(current, wanted)) {
                  differing.add(new ProjectTemplate.Entry(entry.path(), wanted));
               }
            }
         } catch (IOException | RuntimeException e) {
            failure = first(failure, e);
         }
      }

      Path copied = null;
      List<ProjectTemplate.Entry> replace = differing;
      if (!differing.isEmpty()) {
         try {
            for (ProjectTemplate.Entry entry : differing) {
               Path backup = copy.resolve(entry.path());
               Files.createDirectories(backup.getParent());
               Files.copy(root.resolve(entry.path()), backup, StandardCopyOption.COPY_ATTRIBUTES);
               copied = copy;
            }
         } catch (IOException | RuntimeException e) {
            failure = first(failure, e);
            replace = List.of();
         }
      }

      List<Path> written = new ArrayList<>();
      List<Path> replaced = new ArrayList<>();

      for (ProjectTemplate.Entry entry : missing) {
         Path target = root.resolve(entry.path());

         try {
            Files.createDirectories(target.getParent());
            Files.write(target, entry.content(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            written.add(target);
            makeExecutableIfNeeded(target);
         } catch (IOException | RuntimeException e) {
            failure = first(failure, e);
         }
      }

      for (ProjectTemplate.Entry entry : replace) {
         Path target = root.resolve(entry.path());

         try {
            Files.write(target, entry.content(), StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            written.add(target);
            replaced.add(target);
            makeExecutableIfNeeded(target);
         } catch (IOException | RuntimeException e) {
            failure = first(failure, e);
         }
      }

      return new ProjectTemplate.Repaired(List.copyOf(written), List.copyOf(replaced), copied, failure);
   }

   private static void makeExecutableIfNeeded(Path file) {
      if (ExecutableFiles.shouldBeExecutable(file.getFileName().toString())) {
         file.toFile().setExecutable(true, false);
      }
   }

   private static IOException first(IOException current, Exception next) {
      if (current != null) {
         return current;
      } else {
         return next instanceof IOException io ? io : new IOException(next);
      }
   }

   private static String trimSlashes(String path) {
      int from = 0;
      int to = path.length();

      while (from < to && path.charAt(from) == '/') {
         from++;
      }

      while (to > from && path.charAt(to - 1) == '/') {
         to--;
      }

      return path.substring(from, to);
   }

   private static byte[] readAll(ZipInputStream zip) throws IOException {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buffer = new byte[8192];

      for (int n = zip.read(buffer); n > 0; n = zip.read(buffer)) {
         out.write(buffer, 0, n);
      }

      return out.toByteArray();
   }

   public record Entry(String path, byte[] content) {
      public boolean directory() {
         return this.content == null;
      }
   }

   public enum Place {
      SOURCES_ROOT,
      SOURCES,
      PROJECT,
      OUTSIDE;
   }

   public record Repaired(List<Path> written, List<Path> replaced, Path copy, IOException failure) {
      public static ProjectTemplate.Repaired failed(Exception failure) {
         return new ProjectTemplate.Repaired(List.of(), List.of(), null, failure instanceof IOException io ? io : new IOException(failure));
      }
   }
}
