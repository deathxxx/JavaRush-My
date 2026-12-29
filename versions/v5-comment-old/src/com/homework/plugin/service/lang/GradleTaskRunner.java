package com.homework.plugin.service.lang;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import java.util.function.Consumer;

public interface GradleTaskRunner {
   static GradleTaskRunner get() {
      return (GradleTaskRunner)ApplicationManager.getApplication().getService(GradleTaskRunner.class);
   }

   boolean build(Project var1, String var2, String var3, Consumer<Boolean> var4);

   boolean runConfiguration(Project var1, String var2, String var3, String var4, boolean var5);
}
