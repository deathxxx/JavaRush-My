package com.homework.plugin.visualtree;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.task.SubscriptionName;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.intellij.openapi.application.ApplicationManager;

public final class TaskAccessDialogs {
   public static final String PREVIOUS_PART_TEXT = "task.unavailable.previous.part";

   private TaskAccessDialogs() {
   }

   public static void show(TaskCardClick.Action action, Task task) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginPropertiesService properties = (PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class);
      switch (action) {
         case SUBSCRIPTION_REQUIRED:
            PluginNotifications.warnOnce(
               "task.access",
               localizer.getString("task.condition.unavailable.title"),
               String.format(
                     localizer.getString("task.condition.unavailable.subscription"),
                     HtmlSafeText.escape(task.getTitle()),
                     properties.getProperty("subscriptions.link"),
                     SubscriptionName.of(task.getPremiumRequired())
                  )
                  .replace("\n", "<br>")
            );
            break;
         case UNAVAILABLE:
            PluginNotifications.warnOnce(
               "task.access",
               localizer.getString("task.unavailable.title"),
               String.format(localizer.getString("task.unavailable"), properties.getProperty("product.title")).replace("\n", "<br>")
            );
            break;
         case PREVIOUS_PART_REQUIRED:
            PluginNotifications.warnOnce(
               "task.access",
               localizer.getString("task.unavailable.title"),
               String.format(localizer.getString("task.unavailable.previous.part"), HtmlSafeText.escape(task.getTitle())).replace("\n", "<br>")
            );
         case SHOW_PREVIEW:
         case OPEN_DIRECTLY:
         case NOTHING:
      }
   }
}
