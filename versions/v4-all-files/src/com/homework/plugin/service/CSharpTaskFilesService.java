package com.homework.plugin.service;

import com.homework.plugin.client.dto.TaskFileInfo;
import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.service.lang.ProjectViewSteps;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskFileLayout;
import com.homework.plugin.task.TaskKey;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.platform.backend.workspace.WorkspaceModel;
import com.intellij.platform.workspace.storage.url.VirtualFileUrl;
import com.intellij.psi.PsiElement;
import com.jetbrains.rider.projectView.ProjectElementView;
import com.jetbrains.rider.projectView.ProjectEntityView;
import com.jetbrains.rider.projectView.ProjectVirtualFileView;
import com.jetbrains.rider.projectView.actions.ExcludeAction;
import com.jetbrains.rider.projectView.actions.IncludeAction;
import com.jetbrains.rider.projectView.workspace.ProjectModelEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class CSharpTaskFilesService implements TaskFilesService {
   @Override
   public PsiElement getEntryPoint(Task task) {
      Logger.getLogger("Plugin logger").log(Level.WARNING, "CSharpTaskFilesService.getEntryPoint is not implemented");
      return null;
   }

   @Override
   public VirtualFile getEntryPointFile(Task task) {
      VirtualFile[] result = new VirtualFile[1];
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      if (settings.getProfessionOrUnknown() == ProfessionInfo.SQL) {
         ApplicationManager.getApplication().runReadAction(() -> {
            List<VirtualFile> sqlTasks = this.getSqlFilesForTask(task);
            if (sqlTasks.isEmpty()) {
               result[0] = this.getFirstFile(task);
            } else {
               for (VirtualFile htmlFile : sqlTasks) {
                  if (htmlFile.getName().startsWith("solution")) {
                     result[0] = htmlFile;
                     return;
                  }
               }

               result[0] = sqlTasks.get(0);
            }
         });
      } else {
         ApplicationManager.getApplication().runReadAction(() -> {
            List<VirtualFile> pythonFiles = this.getPythonFilesForTask(task);
            if (pythonFiles.isEmpty()) {
               result[0] = this.getFirstFile(task);
            } else {
               for (VirtualFile pythonFile : pythonFiles) {
                  if (pythonFile.getName().contains("task")) {
                     result[0] = pythonFile;
                     return;
                  }
               }

               if (Objects.isNull(result[0])) {
                  result[0] = pythonFiles.get(0);
               }
            }
         });
      }

      return result[0];
   }

   private String layoutOf(Task task, String packagePath, String marker, String serverPath) {
      String destination = TaskFileLayout.destination(packagePath, marker, serverPath);
      if (destination == null) {
         return serverPath;
      }

      if (!TaskFileLayout.matchesTask(packagePath, marker, serverPath)) {
         LOG.log(
            Level.WARNING,
            String.format(
               "Task %s: server path '%s' does not match the task package '%s', file goes to '%s'", task.getKey(), serverPath, packagePath, destination
            )
         );
      }

      return destination;
   }

   @Override
   public String getFilePath(Task task, TaskFileInfo taskFileInfo) {
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      if (task.getNormalizedKey().contains("web")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "web/", taskFileInfo.path);
      } else if (task.getNormalizedKey().contains("python")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "python/", taskFileInfo.path);
      } else if (task.getNormalizedKey().contains("chatgptapp")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "chatgptapp/", taskFileInfo.path);
      } else if (task.getNormalizedKey().contains("csharp")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "csharp/", taskFileInfo.path);
      } else if (TaskKey.isSqlCourse(task.getNormalizedKey())) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "sql/", taskFileInfo.path);
      } else if (task.getNormalizedKey().contains("system")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "system/", taskFileInfo.path);
      } else {
         return taskFileInfo.path;
      }
   }

   @Override
   public void postSaveFilesAction(Task preivousTask, Task newTask) {
      Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
      if (project != null && !project.isDisposed()) {
         List<ProjectElementView> excludeList = new ArrayList<>();
         List<ProjectElementView> includeList = new ArrayList<>();
         TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
            .getService(TaskFilesService.class);
         VirtualFile prevTaskVf = preivousTask == null ? null : taskFilesService.getTaskFilesRootVirtualFile(preivousTask);
         boolean hadPrevious = prevTaskVf != null;
         if (hadPrevious) {
            excludeList.addAll(this.getProjectElementsViewForExclude(prevTaskVf, project));
         }

         if (newTask != null) {
            VirtualFile newTaskVf = taskFilesService.getTaskFilesRootVirtualFile(newTask);
            if (newTaskVf != null) {
               try {
                  includeList.addAll(this.getProjectElementsViewForInclude(newTaskVf, project));
               } catch (Exception var11) {
               }
            }
         }

         ProjectViewSteps.run(
            hadPrevious,
            excludeList,
            includeList,
            work -> ApplicationManager.getApplication().invokeLater(work, PluginUnload.EXPIRED),
            LOG,
            items -> ((ExcludeAction)ActionManager.getInstance().getAction("ExcludeAction")).execute(project, items),
            () -> ActionManager.getInstance().tryToExecute(ActionManager.getInstance().getAction("ExcludeAction"), null, null, null, true),
            items -> ((IncludeAction)ActionManager.getInstance().getAction("IncludeAction")).execute(project, items)
         );
      }
   }

   private List<ProjectElementView> getProjectElementsViewForInclude(VirtualFile virtualFile, Project project) {
      WorkspaceModel workspaceModel = WorkspaceModel.getInstance(project);
      VirtualFileUrl byUrl = workspaceModel.getVirtualFileUrlManager().findByUrl(virtualFile.getUrl());
      ProjectVirtualFileView projectEntityView = new ProjectVirtualFileView(project, virtualFile);
      List<ProjectElementView> list = new ArrayList<>();
      list.add(projectEntityView);
      return list;
   }

   private List<ProjectElementView> getProjectElementsViewForExclude(VirtualFile virtualFile, Project project) {
      WorkspaceModel workspaceModel = WorkspaceModel.getInstance(project);
      return ProjectViewSteps.toExclude(
         workspaceModel.getVirtualFileUrlManager().findByUrl(virtualFile.getUrl()),
         url -> workspaceModel.getCurrentSnapshot().getVirtualFileUrlIndex().findEntitiesByUrl(url).iterator(),
         entity -> entity instanceof ProjectModelEntity,
         entity -> new ProjectEntityView(project, (ProjectModelEntity)entity)
      );
   }
}
