package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.GradleProjects;
import com.homework.plugin.service.lang.GradleSyncEvents;
import com.homework.plugin.util.Failures;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskId;
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskNotificationListener;
import com.intellij.openapi.project.Project;
import java.util.logging.Logger;

public final class JavaGradleSyncListener implements ExternalSystemTaskNotificationListener {
   public void onStart(String projectPath, ExternalSystemTaskId id) {
      try {
         Project project = syncedProject(id);
         GradleProjects gradle = GradleProjects.get();
         if (project != null && gradle != null) {
            gradle.linkStarted(project, projectPath);
         }
      } catch (Exception e) {
         Failures.logUnlessCancelled(log(), "Gradle: sync start of " + projectPath + " not noted", e);
      }
   }

   public void onFailure(String projectPath, ExternalSystemTaskId id, Exception exception) {
      failed(projectPath, id);
   }

   public void onCancel(String projectPath, ExternalSystemTaskId id) {
      failed(projectPath, id);
   }

   private static void failed(String projectPath, ExternalSystemTaskId id) {
      try {
         Project project = syncedProject(id);
         GradleProjects gradle = GradleProjects.get();
         if (project != null && gradle != null) {
            gradle.linkFailed(project, projectPath);
         }
      } catch (Exception e) {
         Failures.logUnlessCancelled(log(), "Gradle: sync failure of " + projectPath + " not noted", e);
      }
   }

   public void onEnd(String projectPath, ExternalSystemTaskId id) {
      try {
         Project project = syncedProject(id);
         if (project == null) {
            return;
         }

         GradleProjects gradle = GradleProjects.get();
         if (gradle != null) {
            gradle.linkEnded(project, projectPath);
         }

         Java2026Workspace workspace = (Java2026Workspace)ApplicationManager.getApplication().getService(Java2026Workspace.class);
         if (workspace != null) {
            workspace.syncEnded(project, projectPath);
         }
      } catch (Exception e) {
         Failures.logUnlessCancelled(log(), "Gradle: sync end of " + projectPath + " not handled", e);
      }
   }

   private static Project syncedProject(ExternalSystemTaskId id) {
      if (id != null && GradleSyncEvents.isSync(id.getProjectSystemId().getId(), id.getType().name())) {
         Project project = id.findProject();
         return project != null && !project.isDisposed() ? project : null;
      } else {
         return null;
      }
   }

   private static Logger log() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }
}
