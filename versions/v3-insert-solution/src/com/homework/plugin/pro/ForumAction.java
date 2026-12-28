package com.homework.plugin.pro;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.task.Task;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import java.util.Objects;
import org.jetbrains.annotations.NotNull;

public class ForumAction extends PluginAction {
   public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
      String host = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("host");
      String discussionPattern = "https://" + host + "/tasks/%s#discussion";
      Task currentTask = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getCurrentTask();
      if (Objects.nonNull(currentTask)) {
         BrowserUtil.browse(String.format(discussionPattern, currentTask.getKey()));
      }
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation()
         .setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.help.discuss"));
   }
}
