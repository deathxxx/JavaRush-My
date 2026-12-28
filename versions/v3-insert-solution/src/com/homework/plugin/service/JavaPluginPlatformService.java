package com.homework.plugin.service;

import com.homework.plugin.service.lang.PluginPlatformService;

public class JavaPluginPlatformService implements PluginPlatformService {
   @Override
   public PluginPlatform getPluginPlatform() {
      return PluginPlatform.INTELLIJ;
   }
}
