package com.homework.plugin.service;

import com.homework.plugin.service.lang.PluginPlatformService;

public class WebPluginPlatformService implements PluginPlatformService {
   @Override
   public PluginPlatform getPluginPlatform() {
      return PluginPlatform.WEB_STORM;
   }
}
