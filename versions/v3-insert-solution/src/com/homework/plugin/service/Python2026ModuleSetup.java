package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.task.Python2026Module;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.WriteIntent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.module.ModifiableModuleModel;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ModuleRootManager;
import com.intellij.openapi.roots.ModuleRootModificationUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.jetbrains.python.run.AbstractPythonRunConfiguration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

final class Python2026ModuleSetup {
   private Python2026ModuleSetup() {
   }

   static void ensureLater(Project project, String normalizedKey) {
      String folder = Python2026Module.courseFolder(normalizedKey);
      if (project != null && folder != null) {
         ApplicationManager.getApplication().invokeLater(() -> WriteIntent.run(() -> ensure(project, folder)), ModalityState.nonModal(), PluginUnload.EXPIRED);
      }
   }

   private static void ensure(Project project, String folder) {
      try {
         String base = project.isDisposed() ? null : project.getBasePath();
         if (base == null) {
            return;
         }

         ModuleManager manager = ModuleManager.getInstance(project);
         Module existing = manager.findModuleByName("python2026");
         boolean anyPythonSdk = !AbstractPythonRunConfiguration.getValidModules(project).isEmpty();
         boolean imlOnDisk = existing == null && Files.exists(Path.of(base, "python2026.iml"));
         Python2026Module.Step step = Python2026Module.plan(folder, anyPythonSdk, existing != null, imlOnDisk, roots(existing, base));
         if (step == Python2026Module.Step.NONE) {
            return;
         }

         String url = VfsUtilCore.pathToUrl(base + "/" + folder);
         WriteAction.run(() -> {
            Module module = existing;
            if (module == null) {
               ModifiableModuleModel model = manager.getModifiableModel();

               try {
                  module = model.newModule(base + "/python2026.iml", "PYTHON_MODULE");
               } catch (RuntimeException failurex) {
                  model.dispose();
                  throw failurex;
               }

               model.commit();
            }

            ModuleRootModificationUtil.updateModel(module, root -> {
               root.addContentEntry(url);
               if (step == Python2026Module.Step.CREATE) {
                  root.inheritSdk();
               }
            });
         });
         log(
            "Python 2026: module python2026"
               + (step == Python2026Module.Step.CREATE ? " created" : " got a root")
               + " "
               + folder
               + "; the interpreter is up to the student (PyCharm offers it above the code)"
         );
      } catch (Exception failure) {
         Failures.logUnlessCancelled(
            ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger(),
            "Python 2026: the module python2026 is not set up",
            failure
         );
      }
   }

   private static List<String> roots(Module module, String base) {
      List<String> result = new ArrayList<>();
      if (module == null) {
         return result;
      }

      String prefix = base.replace('\\', '/') + "/";

      for (String url : ModuleRootManager.getInstance(module).getContentRootUrls()) {
         String path = VfsUtilCore.urlToPath(url).replace('\\', '/');
         result.add(path.startsWith(prefix) ? path.substring(prefix.length()) : path);
      }

      return result;
   }

   private static void log(String message) {
      try {
         ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger().log(Level.INFO, message);
      } catch (RuntimeException var2) {
      }
   }
}
