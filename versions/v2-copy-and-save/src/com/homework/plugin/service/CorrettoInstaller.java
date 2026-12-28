package com.homework.plugin.service;

import com.homework.plugin.util.Failures;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.jetbrains.jps.model.java.JdkVersionDetector.JdkVersionInfo;

final class CorrettoInstaller {
   static final String STAGING_PREFIX = ".jdk-staging-";
   private final CorrettoInstaller.Fetch fetch;
   private final Path sdks;
   private final CorrettoChoice.Machine machine;
   private final Function<Path, JdkVersionInfo> readInfo;
   private final Runnable checkCanceled;
   private final Logger log;

   CorrettoInstaller(
      CorrettoInstaller.Fetch fetch, Path sdks, CorrettoChoice.Machine machine, Function<Path, JdkVersionInfo> readInfo, Runnable checkCanceled, Logger log
   ) {
      this.fetch = fetch;
      this.sdks = sdks;
      this.machine = machine;
      this.readInfo = readInfo;
      this.checkCanceled = checkCanceled;
      this.log = log;
   }

   Path install() {
      Path installed = this.downloadSdk();
      return installed != null ? installed : this.usableOnDisk();
   }

   Path install(String brandHome, String lastHome) {
      Path kept = CorrettoChoice.reusable(brandHome, lastHome, this.readInfo, x$0 -> Files.isRegularFile(x$0), this.machine);
      if (kept != null) {
         this.log.log(Level.INFO, "No course SDK entry; the JDK it pointed to is good and is used again without a download: " + kept);
         return kept;
      } else {
         return this.install();
      }
   }

   Path downloadSdk() {
      return switch (this.machine.os()) {
         case WINDOWS -> this.downloadSdkForWindows();
         case MAC -> this.downloadSdkForMac();
         case LINUX -> this.downloadSdkForLinux();
      };
   }

   private String url(CorrettoChoice.Os os) {
      return CorrettoChoice.url(os, this.machine.process(), this.machine.emulated());
   }

   Path downloadSdkForWindows() {
      String url = this.url(CorrettoChoice.Os.WINDOWS);
      Path tempPath = this.fetch.fetch(url, "corretto-win-", ".zip", null);
      if (tempPath == null) {
         return null;
      }

      try (InputStream inputStream = new FileInputStream(tempPath.toFile())) {
         this.log.log(Level.INFO, String.format("InputStream of %s received.", url));
         ZipInputStream zipInputStream = new ZipInputStream(inputStream);
         extractZip(this.sdks, zipInputStream, this.checkCanceled, this.log);
      } catch (IOException e) {
         this.log.log(Level.SEVERE, "Error while reading ZipInputStream.", e);
      } finally {
         deleteQuietly(tempPath, this.log);
      }

      try (Stream<Path> found = Files.find(this.sdks, 1, (path, attributes) -> path.toString().matches(".*jdk25.*"))) {
         return found.findFirst().orElse(null);
      } catch (IOException | UncheckedIOException e) {
         this.log.log(Level.SEVERE, "Cannot look for the JDK in " + this.sdks, e);
         return null;
      }
   }

   Path downloadSdkForMac() {
      String url = this.url(CorrettoChoice.Os.MAC);
      Path tempPath = this.fetch.fetch(url, "corretto-macos-", ".tar.gz", null);
      if (tempPath == null) {
         return null;
      }

      try {
         this.log.log(Level.INFO, String.format("InputStream of %s received.", url));
         return CorrettoChoice.home(CorrettoChoice.Os.MAC, unpackBeside(tempPath, this.sdks, this.checkCanceled, this.log));
      } catch (IOException | UncheckedIOException e) {
         this.log.log(Level.SEVERE, "Error while extracting tar.gz archive.", e);
         return null;
      } finally {
         deleteQuietly(tempPath, this.log);
      }
   }

   Path downloadSdkForLinux() {
      String url = this.url(CorrettoChoice.Os.LINUX);
      Path tempPath = this.fetch.fetch(url, "corretto-linux-", ".tar.gz", this.sdks);
      if (tempPath == null) {
         return null;
      }

      try {
         return CorrettoChoice.home(CorrettoChoice.Os.LINUX, unpackBeside(tempPath, this.sdks, this.checkCanceled, this.log));
      } catch (IOException | UncheckedIOException e) {
         this.log.log(Level.SEVERE, "Error while extraction tar.gz archive", e);
         return null;
      } finally {
         deleteQuietly(tempPath, this.log);
      }
   }

   Path usableOnDisk() {
      List<Path> dirs;
      try (Stream<Path> children = Files.list(this.sdks)) {
         dirs = children.filter(child -> CorrettoChoice.isOurJdkDir(this.machine.os(), child.getFileName().toString()))
            .filter(x$0 -> Files.isDirectory(x$0))
            .sorted(Comparator.reverseOrder())
            .toList();
      } catch (IOException | UncheckedIOException e) {
         return null;
      }

      for (Path dir : dirs) {
         Path home = CorrettoChoice.home(this.machine.os(), dir);

         JdkVersionInfo info;
         try {
            info = this.readInfo.apply(home);
         } catch (RuntimeException e) {
            info = null;
         }

         if (CorrettoChoice.verdict(info, 25, this.machine) == CorrettoChoice.Verdict.KEEP) {
            return home;
         }
      }

      return null;
   }

   static Path unpackBeside(Path archive, Path sdks, Runnable checkCanceled, Logger log) throws IOException {
      Files.createDirectories(sdks);
      Path staging = Files.createTempDirectory(sdks, ".jdk-staging-");

      try {
         JavaSdkService.extractTarGz(archive, staging, checkCanceled);
         Path unpacked = singleDirectory(staging);
         String name = unpacked.getFileName().toString();
         String free = CorrettoChoice.freeName(name, taken -> Files.exists(sdks.resolve(taken), LinkOption.NOFOLLOW_LINKS));
         if (free == null) {
            throw new IOException("No free directory name for " + name + " in " + sdks);
         }

         Path target = sdks.resolve(free);
         Files.move(unpacked, target, StandardCopyOption.ATOMIC_MOVE);
         if (!free.equals(name)) {
            log.log(Level.INFO, "JDK installed beside the existing " + name + " as " + free);
         }

         return target;
      } finally {
         deleteTree(staging, log);
      }
   }

   static Path singleDirectory(Path staging) throws IOException {
      List<Path> directories;
      try (Stream<Path> children = Files.list(staging)) {
         directories = children.filter(x$0 -> Files.isDirectory(x$0)).toList();
      }

      if (directories.size() != 1) {
         throw new IOException("Expected one JDK directory in the archive, found " + directories.size() + ": " + directories);
      } else {
         return directories.get(0);
      }
   }

   static List<String> sweep(
      CorrettoChoice.Os os,
      Path sdks,
      Collection<String> retired,
      Collection<String> sdkHomes,
      Collection<String> machineTables,
      String userHome,
      long nowMillis,
      Logger log
   ) {
      try (Stream<Path> children = Files.list(sdks)) {
         for (Path child : children.toList()) {
            long age = nowMillis - Files.getLastModifiedTime(child, LinkOption.NOFOLLOW_LINKS).toMillis();
            if (CorrettoChoice.isLeftover(child.getFileName().toString(), age)) {
               log.log(Level.INFO, "Removing a leftover of an interrupted JDK setup: " + child);
               if (Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
                  deleteTree(child, log);
               } else {
                  deleteQuietly(child, log);
               }
            }
         }
      } catch (NoSuchFileException var18) {
      } catch (IOException | UncheckedIOException e) {
         log.log(Level.INFO, "Cannot look for leftovers in " + sdks, e);
      }

      Path root = sdks.toAbsolutePath().normalize();
      List<String> forget = new ArrayList<>();

      for (String entry : retired) {
         Path dir;
         try {
            dir = Path.of(entry).toAbsolutePath().normalize();
         } catch (InvalidPathException e) {
            forget.add(entry);
            continue;
         }

         boolean ours = dir.getFileName() != null && root.equals(dir.getParent()) && CorrettoChoice.isOurJdkDir(os, dir.getFileName().toString());
         if (ours && Files.exists(dir, LinkOption.NOFOLLOW_LINKS)) {
            if (!CorrettoChoice.usedBy(dir, sdkHomes)) {
               if (machineTables != null && !CorrettoChoice.listedIn(dir, machineTables, userHome)) {
                  log.log(Level.INFO, "Removing the previous JDK no SDK points to: " + dir);
                  deleteTree(dir, log);
                  if (!Files.exists(dir, LinkOption.NOFOLLOW_LINKS)) {
                     forget.add(entry);
                  }
               } else {
                  log.log(
                     Level.INFO,
                     "Previous JDK "
                        + dir
                        + " stays: "
                        + (
                           machineTables == null
                              ? "the SDK tables of the IDEs on this computer could not be read"
                              : "an SDK table of an IDE on this computer lists it"
                        )
                  );
               }
            }
         } else {
            forget.add(entry);
         }
      }

      return forget;
   }

   static void deleteTree(Path root, Logger log) {
      if (Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
         try (Stream<Path> walk = Files.walk(root)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
               Files.deleteIfExists(path);
            }
         } catch (IOException | UncheckedIOException e) {
            log.log(Level.INFO, "Could not delete " + root, e);
         }
      }
   }

   private static void deleteQuietly(Path file, Logger log) {
      if (file != null) {
         try {
            Files.deleteIfExists(file);
         } catch (IOException e) {
            log.log(Level.SEVERE, "Failed to delete temp file " + file, e);
         }
      }
   }

   static void extractZip(Path dest, ZipInputStream zis, Runnable checkCanceled, Logger log) {
      try {
         ZipEntry ze = zis.getNextEntry();
         byte[] buffer = new byte[1024];

         while (ze != null) {
            checkCanceled.run();
            Path filePath = Path.of(dest.toString(), ze.getName());
            if (ze.isDirectory()) {
               Files.createDirectories(filePath.getParent());
               if (!Files.exists(filePath)) {
                  Files.createDirectory(filePath);
               }
            } else if (!Files.exists(filePath)) {
               Files.createDirectories(filePath.getParent());
               Path file = Files.createFile(filePath);
               FileOutputStream fos = new FileOutputStream(file.toString());

               int len;
               while ((len = zis.read(buffer)) > 0) {
                  fos.write(buffer, 0, len);
               }

               fos.close();
            }

            ze = zis.getNextEntry();
         }
      } catch (Exception e) {
         Failures.logUnlessCancelled(log, "Error while Unzipping to " + dest, e);
      }
   }

   interface Fetch {
      Path fetch(String var1, String var2, String var3, Path var4);
   }
}
