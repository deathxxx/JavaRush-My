package com.homework.plugin.service;

import com.homework.plugin.client.dto.TaskFileInfo;
import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskFileLayout;
import com.homework.plugin.task.TaskKey;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileVisitor;
import com.intellij.openapi.vfs.VirtualFileVisitor.Option;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiManager;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;

public final class GoTaskFilesService implements TaskFilesService {
   private static final String SOLUTION_FILE = "solution.go";

   @Override
   public PsiElement getEntryPoint(Task task) {
      VirtualFile taskFilesRootVirtualFile = this.getTaskFilesRootVirtualFile(task);
      final VirtualFile[] solutionFile = new VirtualFile[1];
      VfsUtil.visitChildrenRecursively(taskFilesRootVirtualFile, new VirtualFileVisitor<VirtualFile>(new Option[0]) {
         public boolean visitFile(@NotNull VirtualFile file) {
            if (file.getName().endsWith("solution.go")) {
               solutionFile[0] = file;
            }

            return super.visitFile(file);
         }
      });
      if (solutionFile[0] == null) {
         Logger.getLogger("Plugin logger").log(Level.WARNING, "GoTaskFilesService.getEntryPoint: no solution.go in the task files");
         return null;
      } else {
         return PsiManager.getInstance(((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject())
            .findFile(solutionFile[0]);
      }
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
   }
}
