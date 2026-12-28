package com.homework.plugin.service;

import com.homework.plugin.task.GradleUtf8Output;
import com.intellij.openapi.application.ApplicationManager;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

final class GradleUtf8InitScript {
   private GradleUtf8InitScript() {
   }

   static String ensure(Logger log) {
      String root = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("project.root");
      String home = System.getProperty("user.home");
      if (root != null && home != null) {
         Path script;
         try {
            script = GradleUtf8Output.initScriptPath(home, root);
         } catch (InvalidPathException e) {
            log.log(Level.INFO, "Gradle: no path for the UTF-8 init script, programs run through Gradle keep the system encoding: " + e);
            return null;
         }

         GradleUtf8Output.Ensured ensured = GradleUtf8Output.ensureInitScript(script, GradleUtf8Output::writeIfChanged);
         if (ensured.written()) {
            log.log(Level.INFO, "Gradle: " + script + " written for UTF-8 output of programs run through Gradle");
         }

         if (ensured.failure() != null) {
            log.log(
               Level.INFO,
               "Gradle: the UTF-8 init script is not written"
                  + (ensured.path() != null ? ", the previous one stays in use: " : ", programs run through Gradle keep the system encoding: ")
                  + ensured.failure()
            );
         }

         return ensured.path();
      } else {
         log.log(Level.INFO, "Gradle: no home or project.root, programs run through Gradle keep the system encoding");
         return null;
      }
   }
}
