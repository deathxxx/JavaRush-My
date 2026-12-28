package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.intellij.execution.ExecutionException;
import com.intellij.execution.configurations.GeneralCommandLine;
import com.intellij.openapi.application.ApplicationManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryFlag;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.UserPrincipal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

final class RegExport {
   static final long TIMEOUT_SECONDS = 10L;
   static final long KILL_WAIT_SECONDS = 2L;
   static final String FILE = "key.reg";
   private static volatile boolean instead;
   private static final RegExport.Io SYSTEM = new RegExport.Io() {
      @Override
      public void protect(Path folder) throws IOException {
         RegExport.ownerOnly(folder);
      }

      @Override
      public Process start(String... command) throws ExecutionException {
         return new GeneralCommandLine(command).createProcess();
      }
   };

   private RegExport() {
   }

   static boolean instead() {
      return instead;
   }

   static void useInstead(LinkageError missing) {
      if (!instead) {
         instead = true;
         log().log(Level.INFO, "JNA is not available to the plugin, the registry is read with reg export: " + missing);
      }
   }

   static String read(String key, String name) {
      return read(key, name, Path.of(System.getProperty("java.io.tmpdir")), SYSTEM, log());
   }

   static String read(String key, String name, Path temp, RegExport.Io io, Logger log) {
      Path folder = null;
      Process process = null;

      try {
         folder = Files.createTempDirectory(temp, "course-user-path");

         try {
            io.protect(folder);
         } catch (IOException | RuntimeException failure) {
            log.log(Level.INFO, "Owner-only access was not set on the reg export folder: " + failure);
         }

         Path file = folder.resolve("key.reg");
         process = io.start(regExe(System.getenv("SystemRoot")), "export", key, file.toString(), "/y");
         process.getOutputStream().close();
         if (!process.waitFor(10L, TimeUnit.SECONDS)) {
            kill(process);
            log.log(Level.INFO, "reg export did not finish in 10 s: " + key);
            return null;
         }

         if (process.exitValue() == 0 && Files.isRegularFile(file)) {
            return value(Files.readAllBytes(file), key, name);
         }

         log.log(Level.INFO, "reg export failed with exit code " + process.exitValue() + ": " + key);
         return null;
      } catch (ExecutionException | IOException | RuntimeException failure) {
         log.log(Level.INFO, "Registry value was not read with reg export: " + key + " / " + name + ": " + failure);
         return null;
      } catch (InterruptedException interrupted) {
         if (process != null) {
            kill(process);
         }

         Thread.currentThread().interrupt();
         return null;
      } finally {
         erase(folder);
      }
   }

   private static void kill(Process process) {
      try {
         process.destroyForcibly().waitFor(2L, TimeUnit.SECONDS);
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
      }
   }

   static void ownerOnly(Path folder) throws IOException {
      AclFileAttributeView view = Files.getFileAttributeView(folder, AclFileAttributeView.class);
      if (view != null) {
         ownerOnly(view);
      }
   }

   static void ownerOnly(AclFileAttributeView view) throws IOException {
      view.setAcl(List.of(ownerEntry(view.getOwner())));
   }

   static AclEntry ownerEntry(UserPrincipal owner) {
      return AclEntry.newBuilder()
         .setType(AclEntryType.ALLOW)
         .setPrincipal(owner)
         .setPermissions(EnumSet.allOf(AclEntryPermission.class))
         .setFlags(AclEntryFlag.FILE_INHERIT, AclEntryFlag.DIRECTORY_INHERIT)
         .build();
   }

   static String regExe(String systemRoot) {
      if (systemRoot != null && !systemRoot.isBlank()) {
         String root = systemRoot.strip();
         return (root.endsWith("\\") ? root : root + "\\") + "System32\\reg.exe";
      } else {
         return "reg.exe";
      }
   }

   static String value(byte[] file, String key, String name) {
      if (file != null && file.length >= 2 && (file[0] & 255) == 255 && (file[1] & 255) == 254) {
         String text = new String(file, 2, file.length - 2, StandardCharsets.UTF_16LE);
         text = text.replaceAll("\\\\\\r?\\n[ \\t]*", "");
         String wanted = "[" + fullKey(key) + "]";
         boolean inKey = false;

         for (String raw : text.split("\\r?\\n")) {
            String line = raw.strip();
            if (line.startsWith("[")) {
               inKey = line.equalsIgnoreCase(wanted);
            } else if (inKey && line.startsWith("\"")) {
               int end = closingQuote(line, 1);
               if (end >= 0 && end + 1 < line.length() && line.charAt(end + 1) == '=' && unescape(line.substring(1, end)).equalsIgnoreCase(name)) {
                  return data(line.substring(end + 2));
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static String fullKey(String key) {
      String upper = key.toUpperCase(Locale.ROOT);
      if (upper.startsWith("HKCU\\")) {
         return "HKEY_CURRENT_USER" + key.substring(4);
      } else {
         return upper.startsWith("HKLM\\") ? "HKEY_LOCAL_MACHINE" + key.substring(4) : key;
      }
   }

   private static String data(String data) {
      if (data.startsWith("\"")) {
         int end = closingQuote(data, 1);
         return end == data.length() - 1 ? unescape(data.substring(1, end)) : null;
      } else {
         return data.regionMatches(true, 0, "hex(2):", 0, "hex(2):".length()) ? utf16(data.substring("hex(2):".length())) : null;
      }
   }

   private static String utf16(String hex) {
      String[] parts = hex.isBlank() ? new String[0] : hex.split(",");
      if (parts.length % 2 != 0) {
         return null;
      }

      byte[] bytes = new byte[parts.length];

      for (int i = 0; i < parts.length; i++) {
         String part = parts[i].strip();
         if (!part.matches("[0-9a-fA-F]{2}")) {
            return null;
         }

         bytes[i] = (byte)Integer.parseInt(part, 16);
      }

      String value = new String(bytes, StandardCharsets.UTF_16LE);
      int nul = value.indexOf(0);
      return nul >= 0 ? value.substring(0, nul) : value;
   }

   private static int closingQuote(String text, int from) {
      for (int i = from; i < text.length(); i++) {
         char symbol = text.charAt(i);
         if (symbol == '\\') {
            i++;
         } else if (symbol == '"') {
            return i;
         }
      }

      return -1;
   }

   private static String unescape(String text) {
      StringBuilder out = new StringBuilder(text.length());

      for (int i = 0; i < text.length(); i++) {
         char symbol = text.charAt(i);
         out.append(symbol == '\\' && i + 1 < text.length() ? text.charAt(++i) : symbol);
      }

      return out.toString();
   }

   static void erase(Path folder) {
      if (folder != null) {
         List<Path> left = new ArrayList<>();

         try (DirectoryStream<Path> entries = Files.newDirectoryStream(folder)) {
            for (Path entry : entries) {
               if (!deleted(entry)) {
                  left.add(entry);
               }
            }
         } catch (IOException | RuntimeException failure) {
            left.add(folder.resolve("key.reg"));
         }

         if (!deleted(folder)) {
            folder.toFile().deleteOnExit();
            left.forEach(entryx -> entryx.toFile().deleteOnExit());
         }
      }
   }

   private static boolean deleted(Path path) {
      try {
         Files.deleteIfExists(path);
         return true;
      } catch (IOException | RuntimeException failure) {
         return false;
      }
   }

   private static Logger log() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }

   interface Io {
      void protect(Path var1) throws IOException;

      Process start(String... var1) throws ExecutionException, IOException;
   }
}
