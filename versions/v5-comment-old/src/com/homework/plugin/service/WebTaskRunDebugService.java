package com.homework.plugin.service;

import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.homework.plugin.task.CourseCommands;
import com.homework.plugin.task.Task;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import java.nio.file.Path;

public final class WebTaskRunDebugService implements TaskRunDebugService {
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);

   @Override
   public void runTask(Task task) {
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      if (settings.getProfessionOrUnknown() == ProfessionInfo.CHATGPT_APPS) {
         Path taskFilesRootPath = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
            .getService(TaskFilesService.class)
            .getTaskFilesRootPath(task);
         Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
         CourseCommandRunner.run(project, CourseCommands.npmRunDev(taskFilesRootPath.toString(), task.getTitle(), CourseCommandRunner.os()));
      } else {
         BrowserUtil.browse(this.taskFilesService.getEntryPointFile(task));
         MentorRunWatch.openedInBrowser(((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject());
      }
   }

   @Override
   public void debugTask(Task task) {
   }
}
