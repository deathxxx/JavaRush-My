package com.homework.plugin.service.lang;

import com.homework.plugin.client.LinkUrl;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class LinkDownload {
   public static final String STAGING_PREFIX = "jr-link-";
   static final long STALE_MILLIS = 86400000L;
   private static final int CHUNK = 65536;
   private static final Map<Path, AtomicLong> GENERATIONS = new ConcurrentHashMap<>();

   private LinkDownload() {
   }

   public static String describe(List<LinkDownload.Result> results) {
      StringBuilder line = new StringBuilder();

      for (LinkDownload.Result result : results) {
         if (!line.isEmpty()) {
            line.append(", ");
         }

         line.append(result.link().shown()).append(" — ").append(result.placed() ? "placed" : result.failure());
      }

      return line.toString();
   }

   public static long generation(Path taskRoot) {
      return GENERATIONS.computeIfAbsent(key(taskRoot), k -> new AtomicLong()).get();
   }

   public static void raise(Path taskRoot) {
      GENERATIONS.computeIfAbsent(key(taskRoot), k -> new AtomicLong()).incrementAndGet();
   }

   private static Path key(Path taskRoot) {
      return taskRoot.toAbsolutePath().normalize();
   }

   public static List<LinkDownload.Result> fetchAll(
      List<LinkDownload.Link> links,
      Path taskRoot,
      long generation,
      Path staging,
      LinkDownload.Fetch fetch,
      BooleanSupplier cancelled,
      long nowMillis,
      Logger log
   ) {
      sweep(staging, nowMillis, log);
      List<LinkDownload.Result> results = new ArrayList<>();

      for (LinkDownload.Link link : links) {
         if (cancelled.getAsBoolean()) {
            results.add(new LinkDownload.Result(link, LinkDownload.Failure.CANCELLED));
         } else {
            LinkDownload.Failure failure = fetchOne(link, taskRoot, generation, staging, fetch, cancelled, log);
            results.add(new LinkDownload.Result(link, failure));
         }
      }

      return List.copyOf(results);
   }

   static LinkDownload.Failure fetchOne(
      LinkDownload.Link link, Path taskRoot, long generation, Path staging, LinkDownload.Fetch fetch, BooleanSupplier cancelled, Logger log
   ) {
      if (!LinkUrl.fetchable(link.url())) {
         log.log(Level.INFO, "link of " + link.shown() + " is not fetched: the address is not allowed");
         return LinkDownload.Failure.URL;
      }

      if (Files.exists(link.target())) {
         boolean same = sameSum(link.target(), link.size(), link.sha256());
         if (same || !link.replace()) {
            log.log(Level.INFO, "link of " + link.shown() + ": the file is already there" + (same ? " with the same sum" : " with another sum, left as it is"));
            return same ? null : LinkDownload.Failure.EXISTS_OTHER;
         }

         log.log(Level.INFO, "link of " + link.shown() + ": the file is there with another sum, it is replaced by the server copy");
      }

      LinkDownload.Staged staged = stageOne(link, staging, fetch, cancelled, log);

      try {
         if (!staged.ready()) {
            return staged.failure();
         }

         if (generation(taskRoot) == generation && Files.isDirectory(taskRoot)) {
            return link.replace() && Files.exists(link.target()) ? replace(staged.part(), link, log) : place(staged.part(), link, log);
         }

         log.log(Level.INFO, "link of " + link.shown() + ": the task folder was reset while downloading, not placed");
         return LinkDownload.Failure.STALE_FOLDER;
      } finally {
         deleteQuietly(staged.part());
      }
   }

   public static List<LinkDownload.Staged> stageAll(
      List<LinkDownload.Link> links, Path staging, LinkDownload.Fetch fetch, BooleanSupplier cancelled, long nowMillis, Logger log
   ) {
      sweep(staging, nowMillis, log);
      List<LinkDownload.Staged> staged = new ArrayList<>();

      for (LinkDownload.Link link : links) {
         if (cancelled.getAsBoolean()) {
            staged.add(new LinkDownload.Staged(link, null, LinkDownload.Failure.CANCELLED));
         } else {
            staged.add(stageOne(link, staging, fetch, cancelled, log));
         }
      }

      return List.copyOf(staged);
   }

   public static void release(List<LinkDownload.Staged> staged) {
      for (LinkDownload.Staged one : staged) {
         deleteQuietly(one.part());
      }
   }

   static LinkDownload.Staged stageOne(LinkDownload.Link link, Path staging, LinkDownload.Fetch fetch, BooleanSupplier cancelled, Logger log) {
      if (!LinkUrl.fetchable(link.url())) {
         log.log(Level.INFO, "link of " + link.shown() + " is not fetched: the address is not allowed");
         return new LinkDownload.Staged(link, null, LinkDownload.Failure.URL);
      }

      Path part = null;

      LinkDownload.Failure failure;
      try {
         Files.createDirectories(staging);
         part = staging.resolve("jr-link-" + UUID.randomUUID() + ".part");
         Files.createFile(part);
         String sum = download(link, part, fetch, cancelled);
         if (Files.size(part) == link.size() && sum.equalsIgnoreCase(link.sha256())) {
            return new LinkDownload.Staged(link, part, null);
         }

         log.log(
            Level.INFO,
            "link of "
               + link.shown()
               + ": "
               + Files.size(part)
               + " bytes with sha256 "
               + sum
               + " do not match size "
               + link.size()
               + " and sha256 "
               + link.sha256()
         );
         failure = LinkDownload.Failure.BAD_SUM;
      } catch (LinkDownload.TooBig tooBig) {
         log.log(Level.INFO, "link of " + link.shown() + ": " + tooBig.getMessage());
         failure = LinkDownload.Failure.TOO_BIG;
      } catch (LinkDownload.Cancelled | InterruptedIOException cancelledNow) {
         log.log(Level.INFO, "link of " + link.shown() + ": cancelled");
         failure = LinkDownload.Failure.CANCELLED;
      } catch (IOException | RuntimeException failed) {
         log.log(Level.INFO, "link of " + link.shown() + " is not fetched: " + failed);
         failure = LinkDownload.Failure.NETWORK;
      }

      deleteQuietly(part);
      return new LinkDownload.Staged(link, null, failure);
   }

   static LinkDownload.Failure replace(Path part, LinkDownload.Link link, Logger log) {
      try {
         ReplaceFile.withFile(link.target(), part);
      } catch (IOException | RuntimeException failed) {
         log.log(Level.INFO, "link of " + link.shown() + ": the file is not replaced: " + failed);
         return LinkDownload.Failure.NOT_WRITTEN;
      }

      if (!sameSum(link.target(), link.size(), link.sha256())) {
         log.log(Level.INFO, "link of " + link.shown() + ": the replaced file does not match");
         return LinkDownload.Failure.NOT_WRITTEN;
      } else {
         return null;
      }
   }

   private static String download(LinkDownload.Link link, Path part, LinkDownload.Fetch fetch, BooleanSupplier cancelled) throws IOException {
      MessageDigest digest = sha256();
      fetch.fetch(link.url(), in -> {
         try (OutputStream out = Files.newOutputStream(part, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
            byte[] buffer = new byte[65536];
            long total = 0L;

            int read;
            while ((read = in.read(buffer)) != -1) {
               if (cancelled.getAsBoolean()) {
                  throw new LinkDownload.Cancelled();
               }

               total += read;
               if (total > link.size()) {
                  throw new LinkDownload.TooBig(link.size());
               }

               digest.update(buffer, 0, read);
               out.write(buffer, 0, read);
            }
         }
      });
      return HexFormat.of().formatHex(digest.digest());
   }

   static LinkDownload.Failure place(Path part, LinkDownload.Link link, Logger log) {
      Path target = link.target();

      try {
         Files.createDirectories(target.getParent());
      } catch (IOException | RuntimeException e) {
         log.log(Level.INFO, "link of " + link.shown() + ": no folder for it: " + e);
         return LinkDownload.Failure.NOT_WRITTEN;
      }

      try {
         Files.createLink(target, part);
         return null;
      } catch (FileAlreadyExistsException exists) {
         return existing(link, log);
      } catch (IOException | UnsupportedOperationException | SecurityException noLink) {
         log.log(Level.INFO, "link of " + link.shown() + ": no hard link (" + noLink + "), copying");

         try (
            InputStream in = Files.newInputStream(part);
            OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
         ) {
            in.transferTo(out);
         } catch (FileAlreadyExistsException exists) {
            return existing(link, log);
         } catch (IOException | RuntimeException failed) {
            log.log(Level.INFO, "link of " + link.shown() + ": copy failed: " + failed);
            deleteQuietly(target);
            return LinkDownload.Failure.NOT_WRITTEN;
         }

         if (!sameSum(target, link.size(), link.sha256())) {
            log.log(Level.INFO, "link of " + link.shown() + ": the copy does not match, removed");
            deleteQuietly(target);
            return LinkDownload.Failure.NOT_WRITTEN;
         } else {
            return null;
         }
      }
   }

   private static LinkDownload.Failure existing(LinkDownload.Link link, Logger log) {
      boolean same = sameSum(link.target(), link.size(), link.sha256());
      log.log(Level.INFO, "link of " + link.shown() + ": the file appeared while downloading" + (same ? " with the same sum" : ", left as it is"));
      return same ? null : LinkDownload.Failure.EXISTS_OTHER;
   }

   static void sweep(Path staging, long nowMillis, Logger log) {
      if (Files.isDirectory(staging)) {
         try (DirectoryStream<Path> files = Files.newDirectoryStream(staging, "jr-link-*")) {
            for (Path file : files) {
               try {
                  if (Files.isRegularFile(file) && nowMillis - Files.getLastModifiedTime(file).toMillis() > 86400000L) {
                     Files.deleteIfExists(file);
                  }
               } catch (IOException | RuntimeException e) {
                  log.log(Level.INFO, "link staging: " + file.getFileName() + " is not removed: " + e);
               }
            }
         } catch (IOException | RuntimeException e) {
            log.log(Level.INFO, "link staging is not swept: " + e);
         }
      }
   }

   static boolean sameSum(Path file, long size, String sha256) {
      try {
         if (Files.isRegularFile(file) && Files.size(file) == size) {
            MessageDigest digest = sha256();

            try (InputStream in = Files.newInputStream(file)) {
               byte[] buffer = new byte[65536];

               int read;
               while ((read = in.read(buffer)) != -1) {
                  digest.update(buffer, 0, read);
               }
            }

            return HexFormat.of().formatHex(digest.digest()).equals(sha256 == null ? null : sha256.toLowerCase(Locale.ROOT));
         } else {
            return false;
         }
      } catch (IOException | RuntimeException unreadable) {
         return false;
      }
   }

   private static MessageDigest sha256() {
      try {
         return MessageDigest.getInstance("SHA-256");
      } catch (NoSuchAlgorithmException absent) {
         throw new IllegalStateException(absent);
      }
   }

   private static void deleteQuietly(Path file) {
      if (file != null) {
         try {
            Files.deleteIfExists(file);
         } catch (IOException | RuntimeException var2) {
         }
      }
   }

   @FunctionalInterface
   public interface BodyReader {
      void read(InputStream var1) throws IOException;
   }

   static final class Cancelled extends IOException {
      Cancelled() {
         super("cancelled");
      }
   }

   public enum Failure {
      URL,
      NETWORK,
      TOO_BIG,
      BAD_SUM,
      CANCELLED,
      STALE_FOLDER,
      EXISTS_OTHER,
      NOT_WRITTEN;
   }

   @FunctionalInterface
   public interface Fetch {
      void fetch(String var1, LinkDownload.BodyReader var2) throws IOException;
   }

   public record Link(String url, long size, String sha256, Path target, String shown, boolean replace) {
      public Link(String url, long size, String sha256, Path target, String shown) {
         this(url, size, sha256, target, shown, false);
      }
   }

   public record Result(LinkDownload.Link link, LinkDownload.Failure failure) {
      public boolean placed() {
         return this.failure == null;
      }
   }

   public record Staged(LinkDownload.Link link, Path part, LinkDownload.Failure failure) {
      public boolean ready() {
         return this.failure == null;
      }
   }

   static final class TooBig extends IOException {
      TooBig(long size) {
         super("the body is longer than " + size + " bytes");
      }
   }
}
