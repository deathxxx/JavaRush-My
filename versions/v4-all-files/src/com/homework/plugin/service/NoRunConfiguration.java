package com.homework.plugin.service;

import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;

public final class NoRunConfiguration {
   static final String TITLE = "run.no.configuration.title";
   static final String BODY = "run.no.configuration";
   static final String ENTRY_TITLE = "window.error.title";
   static final String ENTRY_BODY = "task.entry.point.missing";

   private NoRunConfiguration() {
   }

   public static void tell(Project project, Task task) {
      told(project, task, "run.no.configuration.title", "run.no.configuration", "start_failed");
   }

   public static void entryMissing(Project project, Task task) {
      told(project, task, "window.error.title", "task.entry.point.missing", "no_entry");
   }

   private static void told(Project project, Task task, String titleKey, String bodyKey, String reason) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      String title = localizer.getString(titleKey);
      String body = String.format(localizer.getString(bodyKey), HtmlSafeText.escape(task == null ? "" : task.getTitle()));
      PluginNotifications.warn(title, body);
      MentorRunWatch.refused(project, reason, title, body);
   }
}
