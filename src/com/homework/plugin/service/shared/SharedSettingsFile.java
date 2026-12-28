package com.homework.plugin.service.shared;

import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.BooleanSupplier;

public class SharedSettingsFile {
   private static final String FILE_NAME = "settings.json";
   private static final DateTimeFormatter BROKEN_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss").withZone(ZoneOffset.UTC);
   private static final String TEMP_PREFIX = "settings.json.jr-";
   private static final long STALE_TEMPORARY_MILLIS = 86400000L;
   private static final char BOM = '\ufeff';
   private static final int MOVE_ATTEMPTS = 3;
   private static final long MOVE_PAUSE_MS = 50L;
   private static final ConcurrentMap<Path, Object> LOCKS = new ConcurrentHashMap<>();
   private final Path path;
   private final ObjectMapper mapper = new ObjectMapper();
   private final SharedSettingsFile.FileMover mover;
   private boolean brokenCopied;

   public SharedSettingsFile(String sharedDirectoryName) {
      this(defaultPath(sharedDirectoryName), SharedSettingsFile.FileMover.ATOMIC);
   }

   public SharedSettingsFile(Path path, SharedSettingsFile.FileMover mover) {
      this.path = path;
      this.mover = mover;
   }

   public static Path defaultPath(String sharedDirectoryName) {
      return Path.of(System.getProperty("user.home"), sharedDirectoryName, "settings.json");
   }

   public Path path() {
      return this.path;
   }

   public SettingsReadResult read() {
      String text;
      try {
         text = Files.readString(this.path, StandardCharsets.UTF_8);
      } catch (NoSuchFileException e) {
         return new SettingsReadResult.Missing();
      } catch (AccessDeniedException e) {
         return new SettingsReadResult.Denied();
      } catch (IOException e) {
         return new SettingsReadResult.Denied();
      }

      text = stripBom(text);

      JsonNode parsed;
      try {
         parsed = this.mapper.readTree(text);
      } catch (IOException e) {
         return this.broken();
      }

      return parsed != null && parsed.isObject() ? new SettingsReadResult.Ok((ObjectNode)parsed) : this.broken();
   }

   public boolean patch(Map<String, String> changes) {
      return this.underLock(() -> this.patchUnlocked(changes));
   }

   private boolean underLock(BooleanSupplier action) {
      synchronized (LOCKS.computeIfAbsent(this.path.toAbsolutePath(), p -> new Object())) {
         return action.getAsBoolean();
      }
   }

   public boolean patchIfChanged(Map<String, String> changes) {
      return this.underLock(() -> {
         SettingsReadResult current = this.read();
         if (current instanceof SettingsReadResult.Ok ok && !this.differs(ok.settings(), changes)) {
            return true;
         } else {
            return !(current instanceof SettingsReadResult.Broken) && !(current instanceof SettingsReadResult.Denied) ? this.patchUnlocked(changes) : false;
         }
      });
   }

   private boolean patchUnlocked(Map<String, String> changes) {
      SettingsReadResult current = this.read();
      ObjectNode settings;
      if (current instanceof SettingsReadResult.Ok ok) {
         settings = ok.settings();
      } else {
         if (!(current instanceof SettingsReadResult.Missing)) {
            return false;
         }

         settings = this.mapper.createObjectNode();
      }

      SharedSettings.applyPatch(settings, changes);
      SharedSettings.normalizeVersion(settings);
      return this.write(settings);
   }

   private boolean differs(ObjectNode settings, Map<String, String> changes) {
      for (Entry<String, String> change : changes.entrySet()) {
         String wanted = change.getValue();
         String actual = SharedSettings.get(settings, change.getKey());
         if (wanted == null ? actual != null : !wanted.equals(actual)) {
            return true;
         }
      }

      return SchemaVersion.parse(settings.get("schemaVersion")) == null
         || !SchemaVersion.parse(settings.get("schemaVersion")).canonical().equals(this.textVersion(settings));
   }

   private String textVersion(ObjectNode settings) {
      JsonNode node = settings.get("schemaVersion");
      return node != null && node.isTextual() ? node.textValue() : null;
   }

   public boolean write(ObjectNode settings) {
      Path dir = this.path.getParent();
      Path tmp = null;

      try {
         Files.createDirectories(dir);
         this.sweepStaleTemporaries(dir);
         tmp = this.createTemporary(dir);
         Files.writeString(tmp, this.render(settings), StandardCharsets.UTF_8);
         this.moveWithRetry(tmp, this.path);
         tmp = null;
         this.restorePermissions(this.path);
         return true;
      } catch (IOException | RuntimeException e) {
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

   private String render(ObjectNode settings) throws IOException {
      DefaultPrettyPrinter printer = new DefaultPrettyPrinter();
      DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
      printer.indentObjectsWith(indenter);
      printer.indentArraysWith(indenter);
      return this.mapper.writer(printer).writeValueAsString(settings) + "\n";
   }

   private Path createTemporary(Path dir) throws IOException {
      String suffix = ".tmp";

      try {
         return Files.createTempFile(dir, "settings.json.jr-", suffix, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
      } catch (UnsupportedOperationException e) {
         return Files.createTempFile(dir, "settings.json.jr-", suffix);
      }
   }

   private void moveWithRetry(Path source, Path target) throws IOException {
      IOException last = null;

      for (int attempt = 1; attempt <= 3; attempt++) {
         try {
            this.mover.move(source, target);
            return;
         } catch (AccessDeniedException e) {
            last = e;
            this.sleep();
         }
      }

      throw last;
   }

   private void sleep() {
      try {
         Thread.sleep(50L);
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
      }
   }

   private void restorePermissions(Path file) {
      try {
         Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
      } catch (IOException | UnsupportedOperationException var3) {
      }
   }

   private void sweepStaleTemporaries(Path dir) {
      try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "settings.json.jr-*")) {
         for (Path stale : stream) {
            try {
               if (isStale(stale, System.currentTimeMillis())) {
                  Files.deleteIfExists(stale);
               }
            } catch (IOException var7) {
            }
         }
      } catch (IOException var9) {
      }
   }

   static boolean isStale(Path file, long nowMillis) throws IOException {
      long age = nowMillis - Files.getLastModifiedTime(file).toMillis();
      return age >= 86400000L;
   }

   static String stripBom(String text) {
      return text != null && !text.isEmpty() && text.charAt(0) == '\ufeff' ? text.substring(1) : text;
   }

   private SettingsReadResult broken() {
      if (this.brokenCopied) {
         return new SettingsReadResult.Broken(null);
      }

      this.brokenCopied = true;
      return new SettingsReadResult.Broken(this.quarantine());
   }

   private Path quarantine() {
      Path copy = this.path.resolveSibling("settings.json.broken-" + BROKEN_STAMP.format(ZonedDateTime.now(ZoneOffset.UTC)));

      try {
         Files.copy(this.path, copy, StandardCopyOption.REPLACE_EXISTING);
         return copy;
      } catch (IOException e) {
         return null;
      }
   }

   public interface FileMover {
      SharedSettingsFile.FileMover ATOMIC = (source, target) -> Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);

      void move(Path var1, Path var2) throws IOException;
   }
}
