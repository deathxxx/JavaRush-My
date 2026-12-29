package com.homework.plugin.service;

import com.homework.plugin.client.dto.TaskFileInfo;
import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskFileLayout;
import com.homework.plugin.task.TaskKey;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import java.util.List;
import java.util.logging.Level;

public final class WebTaskFilesService implements TaskFilesService {
   @Override
   public PsiElement getEntryPoint(Task task) {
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
      } else if (settings.getProfessionOrUnknown() == ProfessionInfo.CHATGPT_APPS) {
         ApplicationManager.getApplication().runReadAction(() -> {
            List<VirtualFile> allFiles = this.getAllEntryPointFiles(task);
            if (allFiles.isEmpty()) {
               result[0] = this.getFirstFile(task);
            } else {
               for (VirtualFile files : allFiles) {
                  if (files.getName().startsWith("page.ts")) {
                     result[0] = files;
                     return;
                  }
               }

               for (VirtualFile files : allFiles) {
                  if (files.getName().startsWith("route.ts")) {
                     result[0] = files;
                     return;
                  }
               }

               result[0] = allFiles.get(0);
            }
         });
      } else {
         ApplicationManager.getApplication().runReadAction(() -> {
            List<VirtualFile> htmlFiles = this.getHtmlFilesForTask(task);
            if (htmlFiles.isEmpty()) {
               result[0] = this.getFirstFile(task);
            } else {
               for (VirtualFile htmlFile : htmlFiles) {
                  if (htmlFile.getName().startsWith("index")) {
                     result[0] = htmlFile;
                     return;
                  }
               }

               for (VirtualFile htmlFile : htmlFiles) {
                  if (htmlFile.getName().startsWith("task")) {
                     result[0] = htmlFile;
                     return;
                  }
               }

               result[0] = htmlFiles.get(0);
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
   public void postSaveFilesAction(Task previousTask, Task newTask) {
   }
}
