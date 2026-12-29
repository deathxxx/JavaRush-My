package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.PluginPlatformService;
import com.homework.plugin.service.lang.SdkService;
import com.homework.plugin.service.lang.SourceCodeFileService;
import com.homework.plugin.service.lang.StyleCheckService;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ApplicationNamesInfo;
import com.intellij.openapi.extensions.ExtensionPointName;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PluginServiceProvider {
   private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   public <T> T getService(Class<T> serviceInterface) {
      if (serviceInterface.equals(PluginPlatformService.class)) {
         return this.getImplementation("pluginPlatform");
      } else if (serviceInterface.equals(SdkService.class)) {
         return this.getImplementation("sdk");
      } else if (serviceInterface.equals(SourceCodeFileService.class)) {
         return this.getImplementation("sourceCodeFile");
      } else if (serviceInterface.equals(StyleCheckService.class)) {
         return this.getImplementation("styleCheck");
      } else if (serviceInterface.equals(TaskFilesService.class)) {
         return this.getImplementation("taskFiles");
      } else {
         return serviceInterface.equals(TaskRunDebugService.class) ? this.getImplementation("taskRunDebug") : null;
      }
   }

   private <T> T getImplementation(String suffix) {
      ExtensionPointName<T> EP_NAME = ExtensionPointName.create(this.getId() + "." + suffix);
      List<T> extensionList = EP_NAME.getExtensionList();
      T chosen = LanguageImplementationPick.pick(extensionList, this.getPlatform());
      if (chosen == null && !extensionList.isEmpty()) {
         LOG.log(
            Level.WARNING,
            "No "
               + LanguageImplementationPick.prefixFor(this.getPlatform())
               + " implementation among "
               + extensionList.size()
               + " for "
               + suffix
               + "; the feature is unavailable in this IDE"
         );
      }

      return chosen;
   }

   private String getId() {
      return ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("plugin.id");
   }

   private PluginPlatform getPlatform() {
      String productName = ApplicationNamesInfo.getInstance().getProductName();
      if (productName.equalsIgnoreCase("PyCharm")) {
         return PluginPlatform.PYCHARM;
      } else if (productName.equalsIgnoreCase("WebStorm")) {
         return PluginPlatform.WEB_STORM;
      } else if (productName.equalsIgnoreCase("Rider")) {
         return PluginPlatform.RIDER;
      } else if (productName.equalsIgnoreCase("clion")) {
         return PluginPlatform.CLION;
      } else {
         return productName.equalsIgnoreCase("goland") ? PluginPlatform.GOLAND : PluginPlatform.INTELLIJ;
      }
   }
}
