package com.homework.plugin.task;

import java.util.List;
import java.util.Locale;

public final class SystemAppFiles {
   public static final List<String> EXTENSIONS = List.of("xls", "xlsx", "xlsm", "pbix", "abf");

   private SystemAppFiles() {
   }

   public static boolean isSystemAppFile(String fileName) {
      if (fileName == null) {
         return false;
      }

      int dot = fileName.lastIndexOf(46);
      return dot >= 0 && EXTENSIONS.contains(fileName.substring(dot + 1).toLowerCase(Locale.ROOT));
   }

   public static String descriptorExtensions() {
      return String.join(";", EXTENSIONS);
   }
}
