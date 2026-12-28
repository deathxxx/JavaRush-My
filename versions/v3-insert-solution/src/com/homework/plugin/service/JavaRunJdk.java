package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.service.lang.LanguageServiceCast;
import com.homework.plugin.service.lang.SdkService;
import com.homework.plugin.task.RunJdk;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleUtilCore;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.projectRoots.JavaSdkType;
import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.roots.ModuleRootManager;
import com.intellij.openapi.roots.ProjectRootManager;
import com.intellij.openapi.vfs.VirtualFile;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class JavaRunJdk {
   public static JavaRunJdk get() {
      return (JavaRunJdk)ApplicationManager.getApplication().getService(JavaRunJdk.class);
   }

   public boolean explain(Project project, String key, VirtualFile[] javaFiles) {
      Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

      try {
         if (project != null && !project.isDisposed()) {
            boolean hasJavaFiles = javaFiles != null && javaFiles.length > 0;
            RunJdk.Reason reason = RunJdk.reason(
               hasJavaFiles,
               () -> usableJdk(project, javaFiles[0]),
               () -> ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).courseNeedsJdk()
            );
            if (reason != RunJdk.Reason.NOT_JDK) {
               log.log(Level.INFO, "Run: " + key + " is not run, the task module has no usable JDK: " + reason);
            }

            boolean told = explainInOrder(reason, () -> offer(project), JavaRunJdk::withoutButton);
            if (told) {
               mentorRefused(project, reason);
            }

            return told;
         } else {
            return false;
         }
      } catch (Exception failure) {
         Failures.logUnlessCancelled(log, "Error while checking the JDK of the task", failure);
         return false;
      }
   }

   static boolean explainInOrder(RunJdk.Reason reason, Runnable offer, Runnable withoutButton) {
      if (reason == RunJdk.Reason.OFFER_JDK) {
         offer.run();
         return true;
      } else if (reason == RunJdk.Reason.NO_JDK_FOR_COURSE) {
         withoutButton.run();
         return true;
      } else {
         return false;
      }
   }

   private static boolean usableJdk(Project project, VirtualFile first) {
      return (Boolean)ApplicationManager.getApplication().runReadAction(() -> {
         Module module = first != null && first.isValid() ? ModuleUtilCore.findModuleForFile(first, project) : null;
         Sdk sdk = module != null ? ModuleRootManager.getInstance(module).getSdk() : ProjectRootManager.getInstance(project).getProjectSdk();
         return RunJdk.usable(sdk != null && sdk.getSdkType() instanceof JavaSdkType, sdk == null ? null : sdk.getHomePath(), JavaRunJdk::isDirectory);
      });
   }

   private static boolean isDirectory(String home) {
      try {
         return Files.isDirectory(Path.of(home));
      } catch (InvalidPathException e) {
         return false;
      }
   }

   private static void offer(Project project) {
      JavaSdkService sdk = LanguageServiceCast.asOrNull(
         ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class)).getService(SdkService.class),
         JavaSdkService.class
      );
      if (sdk == null) {
         withoutButton();
      } else {
         sdk.offerJdkToRun(project);
      }
   }

   private static void mentorRefused(Project project, RunJdk.Reason reason) {
      LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      String body = reason == RunJdk.Reason.OFFER_JDK
         ? texts.getString(JavaSdkService.retryTextKey(CorrettoChoice.Retry.FOR_COURSE))
         : texts.getString("jdk.setup.not.for.course");
      MentorRunWatch.refused(project, "no_jdk", texts.getString(JavaSdkService.retryTitleKey(CorrettoChoice.Retry.FOR_COURSE)), body);
   }

   private static void withoutButton() {
      LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginNotifications.warnOnce(
         "run.result", texts.getString(JavaSdkService.retryTitleKey(CorrettoChoice.Retry.FOR_COURSE)), texts.getString("jdk.setup.not.for.course")
      );
   }
}
