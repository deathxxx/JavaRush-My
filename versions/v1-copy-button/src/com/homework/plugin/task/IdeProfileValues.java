package com.homework.plugin.task;

import com.homework.plugin.service.PluginPlatform;
import java.util.Optional;

public final class IdeProfileValues {
   private IdeProfileValues() {
   }

   public static Optional<String> product(PluginPlatform platform) {
      if (platform == null) {
         return Optional.empty();
      }

      return switch (platform) {
         case INTELLIJ -> Optional.of("idea");
         case PYCHARM -> Optional.of("pycharm");
         case RIDER -> Optional.of("rider");
         default -> Optional.empty();
      };
   }

   public static Optional<PluginPlatform> platform(String product) {
      for (PluginPlatform platform : PluginPlatform.values()) {
         if (product(platform).filter(value -> value.equals(product)).isPresent()) {
            return Optional.of(platform);
         }
      }

      return Optional.empty();
   }
}
