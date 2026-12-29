package com.homework.plugin.service.shared;

import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ProjectProtocolVersion {
   public static final String FILE_NAME = "file-protocol.json";
   static final String SERVERS = "servers";
   static final String TEMP_PREFIX = "file-protocol.json.jr-";
   static final int ATTEMPTS = 3;
   private static final long PAUSE_MS = 50L;
   private static final long STALE_TEMPORARY_MILLIS = 86400000L;
   private static final char BOM = '\ufeff';
   private static final ConcurrentMap<Path, Object> LOCKS = new ConcurrentHashMap<>();
   private final Path path;
   private final ProjectProtocolVersion.FileReader reader;
   private final SharedSettingsFile.FileMover mover;
   private final Logger log;
   private final ObjectMapper mapper = new ObjectMapper();

   public ProjectProtocolVersion(Path path, ProjectProtocolVersion.FileReader reader, SharedSettingsFile.FileMover mover, Logger log) {
      this.path = path;
      this.reader = reader;
      this.mover = mover;
      this.log = log;
   }

   public static Path defaultPath(String sharedDirectoryName) {
      return Path.of(System.getProperty("user.home"), sharedDirectoryName, "file-protocol.json");
   }

   public static String serverKey(String baseUrl) {
      if (baseUrl != null && !baseUrl.isBlank()) {
         String trimmed = baseUrl.trim();

         try {
            URI uri = URI.create(trimmed);
            if (uri.getScheme() != null && uri.getHost() != null) {
               return uri.getScheme().toLowerCase(Locale.ROOT)
                  + "://"
                  + uri.getHost().toLowerCase(Locale.ROOT)
                  + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
            }
         } catch (IllegalArgumentException var3) {
         }

         return trimmed.replaceAll("/+$", "").toLowerCase(Locale.ROOT);
      } else {
         return null;
      }
   }

   public static String rootKey(String root) {
      if (root != null && !root.isBlank()) {
         String key = Normalizer.normalize(root.trim(), Form.NFC).replace('\\', '/');

         while (key.length() > 1 && key.endsWith("/") && !key.matches("[A-Za-z]:/")) {
            key = key.substring(0, key.length() - 1);
         }

         if (key.length() >= 2 && key.charAt(1) == ':' && Character.isLetter(key.charAt(0))) {
            key = Character.toUpperCase(key.charAt(0)) + key.substring(1);
         }

         for (String segment : key.split("/")) {
            if (segment.equals("null")) {
               return null;
            }
         }

         return key;
      } else {
         return null;
      }
   }

   public ProjectProtocolVersion.Read versionOf(String server, String root) {
      String serverKey = serverKey(server);
      String rootKey = rootKey(root);
      if (serverKey != null && rootKey != null) {
         ProjectProtocolVersion.Parsed parsed = this.parse();
         return parsed.unread()
            ? ProjectProtocolVersion.Read.UNREAD
            : new ProjectProtocolVersion.Read(valueOf(parsed.tree().path("servers").path(serverKey).path(rootKey)), false);
      } else {
         return ProjectProtocolVersion.Read.NONE;
      }
   }

   public ProjectProtocolVersion.Write setIfChanged(String server, String root, int version) {
      String serverKey = serverKey(server);
      String rootKey = rootKey(root);
      if (serverKey != null && rootKey != null && (version == 1 || version == 2)) {
         synchronized (LOCKS.computeIfAbsent(this.path.toAbsolutePath(), p -> new Object())) {
            ProjectProtocolVersion.Parsed parsed = this.parse();
            if (parsed.unread()) {
               this.log.log(Level.INFO, "File protocol version not written: " + this.path + " could not be read");
               return ProjectProtocolVersion.Write.NOT_WRITTEN;
            }

            ObjectNode tree = parsed.tree();
            if (valueOf(tree.path("servers").path(serverKey).path(rootKey)) == version) {
               return ProjectProtocolVersion.Write.UNCHANGED;
            }

            ObjectNode serversNode = tree.get("servers") instanceof ObjectNode o ? o : tree.putObject("servers");
            ObjectNode rootsNode = serversNode.get(serverKey) instanceof ObjectNode o ? o : serversNode.putObject(serverKey);
            rootsNode.put(rootKey, version);
            return this.write(tree) ? ProjectProtocolVersion.Write.WRITTEN : ProjectProtocolVersion.Write.NOT_WRITTEN;
         }
      } else {
         return ProjectProtocolVersion.Write.NOT_WRITTEN;
      }
   }

   static int valueOf(JsonNode node) {
      if (node != null && node.isIntegralNumber() && node.canConvertToLong()) {
         long value = node.longValue();
         return value <= 0L ? 0 : (value == 1L ? 1 : 2);
      } else {
         return 0;
      }
   }

   private ProjectProtocolVersion.Parsed parse() {
      String text = null;

      for (int attempt = 1; attempt <= 3; attempt++) {
         try {
            text = this.reader.read(this.path);
            break;
         } catch (NoSuchFileException missing) {
            return new ProjectProtocolVersion.Parsed(this.mapper.createObjectNode(), false);
         } catch (IOException e) {
            if (attempt == 3) {
               this.log.log(Level.INFO, "File protocol version file " + this.path + " could not be read: " + e);
               return new ProjectProtocolVersion.Parsed(null, true);
            }

            pause();
         }
      }

      if (text != null && !text.isEmpty() && text.charAt(0) == '\ufeff') {
         text = text.substring(1);
      }

      try {
         if (this.mapper.readTree(text) instanceof ObjectNode object) {
            return new ProjectProtocolVersion.Parsed(object, false);
         }
      } catch (IOException | RuntimeException var4) {
      }

      this.log.log(Level.INFO, "File protocol version file " + this.path + " is not a JSON object; treated as empty");
      return new ProjectProtocolVersion.Parsed(this.mapper.createObjectNode(), false);
   }

   private boolean write(ObjectNode tree) {
      Path dir = this.path.toAbsolutePath().getParent();
      Path tmp = null;

      try {
         Files.createDirectories(dir);
         sweepStaleTemporaries(dir, System::currentTimeMillis);
         tmp = Files.createTempFile(dir, "file-protocol.json.jr-", ".tmp");
         Files.writeString(tmp, this.render(tree), StandardCharsets.UTF_8);
         this.moveWithRetry(tmp, this.path);
         tmp = null;
         return true;
      } catch (IOException | RuntimeException e) {
         this.log.log(Level.INFO, "File protocol version not written to " + this.path + ": " + e);
         return false;
      } finally {
         if (tmp != null) {
            try {
               Files.deleteIfExists(tmp);
            } catch (IOException var14) {
            }
         }
      }
   }

   private String render(ObjectNode tree) throws IOException {
      DefaultPrettyPrinter printer = new DefaultPrettyPrinter();
      DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
      printer.indentObjectsWith(indenter);
      printer.indentArraysWith(indenter);
      return this.mapper.writer(printer).writeValueAsString(tree) + "\n";
   }

   private void moveWithRetry(Path source, Path target) throws IOException {
      AccessDeniedException last = null;

      for (int attempt = 1; attempt <= 3; attempt++) {
         try {
            this.mover.move(source, target);
            return;
         } catch (AccessDeniedException e) {
            last = e;
            pause();
         }
      }

      throw last;
   }

   static void sweepStaleTemporaries(Path dir, Supplier<Long> now) {
      try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "file-protocol.json.jr-*")) {
         for (Path stale : stream) {
            try {
               if (now.get() - Files.getLastModifiedTime(stale).toMillis() >= 86400000L) {
                  Files.deleteIfExists(stale);
               }
            } catch (IOException var7) {
            }
         }
      } catch (IOException var9) {
      }
   }

   private static void pause() {
      try {
         Thread.sleep(50L);
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
      }
   }

   @FunctionalInterface
   public interface FileReader {
      ProjectProtocolVersion.FileReader UTF8 = file -> Files.readString(file, StandardCharsets.UTF_8);

      String read(Path var1) throws IOException;
   }

   private record Parsed(ObjectNode tree, boolean unread) {
   }

   public record Read(int version, boolean unread) {
      static final ProjectProtocolVersion.Read NONE = new ProjectProtocolVersion.Read(0, false);
      static final ProjectProtocolVersion.Read UNREAD = new ProjectProtocolVersion.Read(0, true);

      public boolean sendsV2() {
         return this.version == 2;
      }
   }

   public enum Write {
      WRITTEN,
      UNCHANGED,
      NOT_WRITTEN;
   }
}
