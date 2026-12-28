package com.homework.plugin.service;

import com.homework.plugin.client.FileProtocol;
import com.homework.plugin.service.shared.PlatformAddressService;
import com.homework.plugin.service.shared.ProjectProtocolVersion;
import com.homework.plugin.service.shared.SharedFiles;
import com.homework.plugin.service.shared.SharedSettingsFile;
import com.intellij.openapi.application.ApplicationManager;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class FileProtocolProject {
   private FileProtocolProject() {
   }

   public static ProjectProtocolVersion.Write markV2(Logger log) {
      return markV2(FileProtocol.isEnabled(), () -> file(log), FileProtocolProject::server, FileProtocolProject::root, log);
   }

   public static boolean sendsV2(Logger log) {
      return sendsV2(FileProtocol.isEnabled(), () -> file(log), FileProtocolProject::server, FileProtocolProject::root, log);
   }

   public static FileProtocolProject.SentTo sentTo(Logger log) {
      return sentTo(FileProtocol.isEnabled(), FileProtocolProject::server, FileProtocolProject::root, log);
   }

   static FileProtocolProject.SentTo sentTo(boolean switchOn, Supplier<String> server, Supplier<String> root, Logger log) {
      if (!switchOn) {
         return null;
      }

      try {
         return new FileProtocolProject.SentTo(server.get(), root.get());
      } catch (RuntimeException e) {
         log.log(Level.INFO, "File protocol version is not read: the send key is not known: " + e);
         return null;
      }
   }

   public static boolean sendsV2(FileProtocolProject.SentTo at, Logger log) {
      return at != null && sendsV2(FileProtocol.isEnabled(), () -> file(log), at::server, at::root, log);
   }

   public static ProjectProtocolVersion.Write markAfterRun(int version, FileProtocolProject.SentTo at, Logger log) {
      return markVersion(FileProtocol.isEnabled(), version, () -> file(log), at::server, at::root, log);
   }

   static ProjectProtocolVersion.Write markV2(
      boolean switchOn, Supplier<ProjectProtocolVersion> file, Supplier<String> server, Supplier<String> root, Logger log
   ) {
      return markVersion(switchOn, 2, file, server, root, log);
   }

   static ProjectProtocolVersion.Write markVersion(
      boolean switchOn, int version, Supplier<ProjectProtocolVersion> file, Supplier<String> server, Supplier<String> root, Logger log
   ) {
      if (!switchOn) {
         log.log(Level.INFO, "A v2 answer while the file protocol switch is off: the project version is not written, sending stays v1");
         return ProjectProtocolVersion.Write.NOT_WRITTEN;
      }

      try {
         ProjectProtocolVersion.Write write = file.get().setIfChanged(server.get(), root.get(), version);
         if (write == ProjectProtocolVersion.Write.NOT_WRITTEN) {
            log.log(Level.INFO, "File protocol version " + version + " is not written: sending follows the file until the next answer");
         }

         return write;
      } catch (RuntimeException e) {
         log.log(Level.INFO, "File protocol version " + version + " is not written: " + e);
         return ProjectProtocolVersion.Write.NOT_WRITTEN;
      }
   }

   static boolean sendsV2(boolean switchOn, Supplier<ProjectProtocolVersion> file, Supplier<String> server, Supplier<String> root, Logger log) {
      if (!switchOn) {
         return false;
      }

      try {
         return file.get().versionOf(server.get(), root.get()).sendsV2();
      } catch (RuntimeException e) {
         log.log(Level.INFO, "File protocol version is not read: " + e);
         return false;
      }
   }

   private static ProjectProtocolVersion file(Logger log) {
      return new ProjectProtocolVersion(
         ProjectProtocolVersion.defaultPath(SharedFiles.directoryName()), ProjectProtocolVersion.FileReader.UTF8, SharedSettingsFile.FileMover.ATOMIC, log
      );
   }

   private static String server() {
      return ((PlatformAddressService)ApplicationManager.getApplication().getService(PlatformAddressService.class)).baseUrl();
   }

   private static String root() {
      return ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).getProjectFilePathAsString();
   }

   public record SentTo(String server, String root) {
   }
}
