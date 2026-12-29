package com.homework.plugin.service;

import com.homework.plugin.service.lang.PluginPlatformService;

public class GoPluginPlatformService implements PluginPlatformService {
   @Override
   public PluginPlatform getPluginPlatform() {
      return PluginPlatform.GOLAND;
   }
}
