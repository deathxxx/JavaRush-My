package com.homework.plugin.service;

import com.homework.plugin.service.lang.PluginPlatformService;

public class PythonPluginPlatformService implements PluginPlatformService {
   @Override
   public PluginPlatform getPluginPlatform() {
      return PluginPlatform.PYCHARM;
   }
}
