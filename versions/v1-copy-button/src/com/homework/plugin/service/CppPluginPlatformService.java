package com.homework.plugin.service;

import com.homework.plugin.service.lang.PluginPlatformService;

public class CppPluginPlatformService implements PluginPlatformService {
   @Override
   public PluginPlatform getPluginPlatform() {
      return PluginPlatform.CLION;
   }
}
