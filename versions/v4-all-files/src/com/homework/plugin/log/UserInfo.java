package com.homework.plugin.log;

import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PluginVersion;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.UserSettingsService;
import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.roots.ProjectRootManager;
import com.intellij.openapi.util.SystemInfo;
import java.util.Objects;

public class UserInfo {
   private static final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private static final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   public String userId = "0";
   public String ideaVersion = "0";
   public String sdkName = "0";
   public String osName = "0";
   public String osVersion = "0";
   public String osArch = "0";
   public String pluginVersion = "0";
   public String interfaceLanguage = "0";

   public static String currentUserId() {
      return settings.getUserId();
   }

   public static UserInfo getUserInfo() {
      UserInfo userInfo = new UserInfo();
      String userId = settings.getUserId();
      if (Objects.nonNull(userId)) {
         userInfo.userId = userId;
      }

      userInfo.ideaVersion = ApplicationInfo.getInstance().getFullVersion();
      Project currentProject = pluginRegistry.getCurrentProject();
      if (Objects.nonNull(currentProject)) {
         ProjectRootManager manager;
         try {
            manager = ProjectRootManager.getInstance(currentProject);
         } catch (Exception ignored) {
            manager = null;
         }

         if (Objects.nonNull(manager)) {
            Sdk projectSdk = manager.getProjectSdk();
            if (Objects.nonNull(projectSdk)) {
               userInfo.sdkName = projectSdk.getName();
            }
         }
      }

      userInfo.osName = SystemInfo.OS_NAME;
      userInfo.osVersion = SystemInfo.OS_VERSION;
      userInfo.osArch = SystemInfo.OS_ARCH;
      userInfo.pluginVersion = PluginVersion.current();
      userInfo.interfaceLanguage = ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class))
         .getUserSettings()
         .getInterfaceLanguage()
         .name();
      return userInfo;
   }
}
