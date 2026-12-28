package com.homework.plugin.ui;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class AvatarFiles {
   public static final String ORIGIN = "origin.png";

   private AvatarFiles() {
   }

   public static boolean allPresent(Path smallDir, Path bigDir, List<String> variantNames) {
      if (smallDir == null || bigDir == null || variantNames == null || variantNames.isEmpty()) {
         return false;
      }

      if (!isReadableFile(smallDir.resolve("origin.png"))) {
         return false;
      }

      for (String variant : variantNames) {
         String fileName = variant + ".png";
         if (!isReadableFile(smallDir.resolve(fileName)) || !isReadableFile(bigDir.resolve(fileName))) {
            return false;
         }
      }

      return true;
   }

   private static boolean isReadableFile(Path file) {
      try {
         return Files.isRegularFile(file) && Files.size(file) > 0L;
      } catch (Exception cannotTell) {
         return false;
      }
   }
}
