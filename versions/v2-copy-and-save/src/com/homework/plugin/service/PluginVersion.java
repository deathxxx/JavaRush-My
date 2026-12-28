package com.homework.plugin.service;

import com.intellij.openapi.application.ApplicationManager;

public final class PluginVersion {
   public static final String UNKNOWN = "unknown";

   private PluginVersion() {
   }

   public static String current() {
      String version = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
         .getPropertyOrDefault("plugin.version", "");
      return value(version);
   }

   public static String value(String fromProperties) {
      if (fromProperties == null) {
         return "unknown";
      }

      String trimmed = fromProperties.strip();
      return !trimmed.isEmpty() && !trimmed.startsWith("@") ? trimmed : "unknown";
   }
}
