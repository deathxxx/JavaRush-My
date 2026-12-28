package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.GradleProjects;
import com.homework.plugin.util.Failures;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.externalSystem.service.project.manage.ProjectDataImportListener;
import com.intellij.openapi.project.Project;

public final class JavaGradleImportListener implements ProjectDataImportListener {
   private final Project project;

   public JavaGradleImportListener(Project project) {
      this.project = project;
   }

   public void onImportFinished(String projectPath) {
      this.reconcile(projectPath);
   }

   public void onImportFailed(String projectPath, Throwable t) {
      this.reconcile(projectPath);
   }

   private void reconcile(String projectPath) {
      try {
         GradleProjects gradle = GradleProjects.get();
         if (gradle != null) {
            gradle.importEnded(this.project, projectPath);
         }

         Java2026Workspace workspace = (Java2026Workspace)ApplicationManager.getApplication().getService(Java2026Workspace.class);
         if (workspace != null) {
            workspace.reconcile(this.project);
         }
      } catch (Exception e) {
         Failures.logUnlessCancelled(
            ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger(),
            "Gradle: import end of " + projectPath + " not handled",
            e
         );
      }
   }
}
