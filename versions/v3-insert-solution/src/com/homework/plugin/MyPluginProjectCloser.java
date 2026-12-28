package com.homework.plugin;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.synchronizer.SynchronizeManager;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.task.TaskTrees;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectCloseHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;

public class MyPluginProjectCloser implements ProjectCloseHandler {
   private static final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
   private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   protected static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   public boolean canClose(@NotNull Project project) {
      if (((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).isCurrentProjectEqualToNeeded(project)) {
         TaskTree taskTree = this.taskDispatcher.getTaskTree();
         if (TaskTrees.worthSaving(taskTree)) {
            settings.setTaskTree(taskTree);
         } else {
            LOG.log(
               Level.INFO,
               TaskTrees.isSkeleton(taskTree)
                  ? "Course skeleton is not saved on purpose; it is cheap to rebuild"
                  : "Task tree has no tasks; the saved one is left untouched"
            );
         }

         this.repaintService.saveVisualState();
         SynchronizeManager synchronizeManager = SynchronizeManager.getInstance();
         synchronizeManager.stopSynchronizers();
         LOG.log(Level.INFO, "Synchronizers stopped");
         LOG.log(Level.INFO, String.format("Project %s closed", project.getName()));
      }

      return true;
   }
}
