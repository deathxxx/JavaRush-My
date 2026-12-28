package com.homework.plugin.service.shared;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.homework.plugin.service.PluginPropertiesService;
import com.intellij.openapi.application.ApplicationManager;

public class PlatformAddressService {
   private final String baseUrl;
   private final String productHost = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
      .getProperty("host");
   private final boolean fromSharedFile;

   public PlatformAddressService() {
      String fromFile = this.readApiUrlQuietly();
      this.baseUrl = PlatformAddress.choose(fromFile, this.productHost);
      this.fromSharedFile = fromFile != null && this.baseUrl.equals(fromFile.trim().replaceAll("/+$", ""));
   }

   public String baseUrl() {
      return this.baseUrl;
   }

   public String host() {
      return PlatformAddress.hostOf(this.baseUrl);
   }

   public String productHost() {
      return this.productHost;
   }

   public boolean isFromSharedFile() {
      return this.fromSharedFile;
   }

   private String readApiUrlQuietly() {
      try {
         if (SharedFiles.settings().read() instanceof SettingsReadResult.Ok ok) {
            ObjectNode settings = ok.settings();
            return SharedSettings.get(settings, "apiUrl");
         } else {
            return null;
         }
      } catch (RuntimeException e) {
         return null;
      }
   }
}
