package com.homework.plugin.util;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.util.Key;

public final class ProjectKeys {
   private ProjectKeys() {
   }

   public static <T> Key<T> create(String name) {
      Key<T> key = Key.create(name);
      PluginUnload.onUnload(() -> {
         for (Project project : ProjectManager.getInstance().getOpenProjects()) {
            project.putUserData(key, null);
         }
      });
      return key;
   }
}
