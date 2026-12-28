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
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.util.PsiClassUtil;
import com.intellij.psi.util.PsiMethodUtil;
import com.intellij.psi.util.PsiUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

public final class JavaTaskFilesService implements TaskFilesService {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);

   public PsiClass getEntryPoint(Task task) {
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      if (settings.getProfessionOrUnknown() == ProfessionInfo.KOTLIN) {
         return null;
      }

      for (VirtualFile javaFile : this.getJavaFilesForTask(task)) {
         PsiJavaFile psiFile = (PsiJavaFile)PsiUtil.getPsiFile(this.pluginRegistry.getCurrentProject(), javaFile);
         PsiClass[] classes = psiFile.getClasses();

         for (PsiClass aClass : classes) {
            if (PsiMethodUtil.findMainMethod(aClass) != null) {
               return aClass;
            }
         }
      }

      return null;
   }

   @Override
   public VirtualFile getEntryPointFile(Task task) {
      VirtualFile[] result = new VirtualFile[1];
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      List<VirtualFile> htmlFiles = new ArrayList<>();
      List<VirtualFile> sqlFiles = new ArrayList<>();
      ApplicationManager.getApplication().runReadAction(() -> {
         htmlFiles.addAll(this.getHtmlFilesForTask(task));
         sqlFiles.addAll(this.getSqlFilesForTask(task));
      });
      if (!htmlFiles.isEmpty()) {
         ApplicationManager.getApplication().runReadAction(() -> {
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
         });
      } else if (!sqlFiles.isEmpty()) {
         ApplicationManager.getApplication().runReadAction(() -> {
            List<VirtualFile> sqlTasks = sqlFiles;

            for (VirtualFile htmlFile : sqlTasks) {
               if (htmlFile.getName().startsWith("solution")) {
                  result[0] = htmlFile;
                  return;
               }
            }

            result[0] = sqlTasks.get(0);
         });
      } else {
         ApplicationManager.getApplication().runReadAction(() -> {
            List<VirtualFile> javaFiles = this.getJavaEntryPointFiles(task);
            if (javaFiles.isEmpty()) {
               result[0] = this.getFirstFile(task);
            } else {
               for (VirtualFile javaFile : javaFiles) {
                  if (javaFile.getName().endsWith("App.java")) {
                     result[0] = javaFile;
                     return;
                  }
               }

               for (VirtualFile javaFile : javaFiles) {
                  PsiJavaFile psiFile = (PsiJavaFile)PsiUtil.getPsiFile(this.pluginRegistry.getCurrentProject(), javaFile);
                  PsiClass[] classes = psiFile.getClasses();

                  for (PsiClass aClass : classes) {
                     if (PsiClassUtil.isRunnableClass(aClass, true)) {
                        result[0] = javaFile;
                        return;
                     }
                  }
               }

               if (result[0] == null) {
                  result[0] = this.getFirstFile(task);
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
      if (TaskKey.isSqlCourse(task.getNormalizedKey())) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "sql/", taskFileInfo.path);
      } else if (TaskKey.isWebCourse(task.getNormalizedKey())) {
         return taskFileInfo.path;
      } else if (settings.getProfessionOrUnknown() == ProfessionInfo.FRONTEND_FULLSTACK) {
         return taskFileInfo.path;
      } else if (TaskKey.isJava25Course(task.getNormalizedKey()) && !taskFileInfo.path.contains("javarush")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "java/", taskFileInfo.path);
      } else if (task.getNormalizedKey().contains("python")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "python/", taskFileInfo.path);
      } else if (task.getNormalizedKey().contains("system")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "system/", taskFileInfo.path);
      } else if (task.getNormalizedKey().contains("swift")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return this.layoutOf(task, toPackageName, "swift/", taskFileInfo.path);
      } else if (settings.getProfessionOrUnknown() == ProfessionInfo.JAVA_MARATHON && taskFileInfo.path.contains("marathon/halloweenbot/myproject")) {
         String toPackageName = this.taskKeyToPackageName(task.getNormalizedKey());
         return TaskFileLayout.inside(toPackageName, taskFileInfo.path.replace("marathon/halloweenbot", ""));
      } else {
         return taskFileInfo.path;
      }
   }

   @Override
   public void postSaveFilesAction(Task previousTask, Task newTask) {
   }

   @Override
   public void taskFilesReady(Task task) {
      if (task != null && task.getKey() != null && TaskKey.isJava2026(task.getNormalizedKey())) {
         Java2026Workspace workspace = (Java2026Workspace)ApplicationManager.getApplication().getService(Java2026Workspace.class);
         if (workspace != null) {
            workspace.taskOpened(this.pluginRegistry.getCurrentProject(), task, this.getTaskFilesRootPath(task));
         }
      }
   }
}
