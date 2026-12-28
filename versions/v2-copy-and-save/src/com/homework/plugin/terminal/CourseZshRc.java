package com.homework.plugin.terminal;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.logging.Level;
import java.util.logging.Logger;

final class CourseZshRc {
   static final String FOLDER = "zsh";
   static final Map<String, String> FILES = files();

   private CourseZshRc() {
   }

   private static Map<String, String> files() {
      Map<String, String> files = new LinkedHashMap<>();
      files.put(".zshenv", "/terminal/zsh/zshenv.zsh");
      files.put(".zprofile", "/terminal/zsh/zprofile.zsh");
      files.put(".zshrc", "/terminal/zsh/zshrc.zsh");
      files.put(".zlogin", "/terminal/zsh/zlogin.zsh");
      return Collections.unmodifiableMap(files);
   }

   static String path(String systemDir, String pluginId, Logger log) {
      try {
         Map<String, byte[]> contents = new LinkedHashMap<>();

         for (Entry<String, String> file : FILES.entrySet()) {
            byte[] content = CourseBashRc.content(file.getValue());
            if (content == null) {
               log.log(Level.INFO, "Course terminal zsh file is missing from the plugin: " + file.getValue());
               return null;
            }

            contents.put(file.getKey(), content);
         }

         Path folder = folder(systemDir, pluginId);

         for (Entry<String, byte[]> file : contents.entrySet()) {
            CourseBashRc.ensure(folder.resolve(file.getKey()), file.getValue());
         }

         return folder.toString();
      } catch (IOException | UncheckedIOException | InvalidPathException failure) {
         log.log(Level.INFO, "Cannot write the course terminal zsh files, the tab starts as the IDE built it", failure);
         return null;
      }
   }

   static Path folder(String systemDir, String pluginId) {
      return CourseBashRc.folder(systemDir, pluginId).resolve("zsh");
   }
}
