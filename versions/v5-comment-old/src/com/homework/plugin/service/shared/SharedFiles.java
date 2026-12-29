package com.homework.plugin.service.shared;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.PluginPropertiesService;
import com.intellij.openapi.application.ApplicationManager;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class SharedFiles {
   private static volatile boolean fallbackReported;

   private SharedFiles() {
   }

   public static SharedSettingsFile settings() {
      return new SharedSettingsFile(directoryName());
   }

   public static String directoryName() {
      PluginPropertiesService properties = (PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class);
      String name = SharedDirectory.nameFrom(properties.getProperty("shared.dir"));
      if (name != null) {
         return name;
      }

      String fallback = SharedDirectory.fallbackFor(properties.getProperty("product"));
      if (!fallbackReported) {
         fallbackReported = true;
         Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
         log.log(
            Level.WARNING,
            "Shared directory name is missing from the product properties (shared.dir), falling back to a name derived from the brand: " + fallback
         );
      }

      if (fallback == null) {
         throw new IllegalStateException("product properties are missing entirely: neither shared.dir nor product is set");
      } else {
         return fallback;
      }
   }
}
