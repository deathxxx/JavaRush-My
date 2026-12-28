package com.homework.plugin.terminal;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

final class CourseBashRc {
   static final String RESOURCE = "/terminal/course-bash-rc.bash";
   static final String FILE_NAME = "course-bash-rc.bash";
   static final String POSIX_RESOURCE = "/terminal/course-bash-rc-posix.bash";
   static final String POSIX_FILE_NAME = "course-bash-rc-posix.bash";

   private CourseBashRc() {
   }

   static String path(String systemDir, String pluginId, Logger log) {
      return write(systemDir, pluginId, "/terminal/course-bash-rc.bash", "course-bash-rc.bash", log);
   }

   static String posixPath(String systemDir, String pluginId, Logger log) {
      return write(systemDir, pluginId, "/terminal/course-bash-rc-posix.bash", "course-bash-rc-posix.bash", log);
   }

   private static String write(String systemDir, String pluginId, String resource, String fileName, Logger log) {
      try {
         byte[] content = content(resource);
         if (content == null) {
            log.log(Level.INFO, "Course terminal rc file is missing from the plugin: " + resource);
            return null;
         } else {
            return ensure(folder(systemDir, pluginId).resolve(fileName), content).toString();
         }
      } catch (IOException | UncheckedIOException | InvalidPathException failure) {
         log.log(Level.INFO, "Cannot write the course terminal rc file " + fileName + ", the tab starts as the IDE built it", failure);
         return null;
      }
   }

   static Path target(String systemDir, String pluginId) {
      return folder(systemDir, pluginId).resolve("course-bash-rc.bash");
   }

   static Path folder(String systemDir, String pluginId) {
      String folder = pluginId != null && !pluginId.isBlank() ? pluginId : "hitech-plugin";
      return Path.of(systemDir, folder, "terminal");
   }

   static byte[] content() throws IOException {
      return content("/terminal/course-bash-rc.bash");
   }

   static byte[] content(String resource) throws IOException {
      try (InputStream in = CourseBashRc.class.getResourceAsStream(resource)) {
         if (in == null) {
            return null;
         }

         String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
         return text.replace("\r\n", "\n").replace("\r", "\n").getBytes(StandardCharsets.UTF_8);
      }
   }

   static synchronized Path ensure(Path target, byte[] content) throws IOException {
      if (Files.isRegularFile(target) && Arrays.equals(Files.readAllBytes(target), content)) {
         return target;
      }

      Path folder = target.toAbsolutePath().getParent();
      Files.createDirectories(folder);
      Path temp = Files.createTempFile(folder, "course-bash-rc.bash", ".tmp");

      try {
         Files.write(temp, content);

         try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException notAtomic) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(temp);
      }

      return target;
   }
}
