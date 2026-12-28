package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.GradleStudentLinks;
import com.homework.plugin.service.lang.GradleSyncEvents;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.ProjectKeys;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.externalSystem.ExternalSystemManager;
import com.intellij.openapi.externalSystem.settings.ExternalProjectSettings;
import com.intellij.openapi.externalSystem.settings.ExternalSystemSettingsListenerEx;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Key;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

public final class JavaGradleUnlinkListener implements ExternalSystemSettingsListenerEx {
   private static final Key<GradleStudentLinks> STUDENT_LINKS = ProjectKeys.create("com.homework.plugin.gradle.studentLinks");

   public void onProjectsUnlinked(Project project, ExternalSystemManager<?, ?, ?, ?, ?> manager, Set<String> linkedProjectPaths) {
      try {
         if (project == null || project.isDisposed() || manager == null || linkedProjectPaths == null) {
            return;
         }

         Java2026Workspace workspace = (Java2026Workspace)ApplicationManager.getApplication().getService(Java2026Workspace.class);
         if (workspace == null) {
            return;
         }

         String systemId = manager.getSystemId().getId();

         for (String path : linkedProjectPaths) {
            if (GradleSyncEvents.isStudentUnlink(systemId, JavaGradleProjects.unlinkingNow(project, path))) {
               workspace.studentUnlinked(project, path);
            }
         }
      } catch (Exception e) {
         Failures.logUnlessCancelled(
            ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger(),
            "Gradle: unlink of " + linkedProjectPaths + " not handled",
            e
         );
      }
   }

   public void onProjectsLinked(Project project, ExternalSystemManager<?, ?, ?, ?, ?> manager, Collection<? extends ExternalProjectSettings> settings) {
      try {
         if (project == null || project.isDisposed() || manager == null || settings == null) {
            return;
         }

         String systemId = manager.getSystemId().getId();
         List<String> candidates = new ArrayList<>();

         for (String path : pathsOf(settings)) {
            if (GradleSyncEvents.isStudentLink(systemId, JavaGradleProjects.linkingNow(project, path))) {
               candidates.add(path);
            }
         }

         if (candidates.isEmpty()) {
            return;
         }

         GradleStudentLinks links = studentLinks(project);
         links.linked(candidates);
         ApplicationManager.getApplication().invokeLater(() -> linkedByStudent(project, links.take(candidates)), PluginUnload.or(project.getDisposed()));
      } catch (Exception e) {
         Failures.logUnlessCancelled(log(), "Gradle: link of " + settings + " not handled", e);
      }
   }

   public void onProjectsLoaded(Project project, ExternalSystemManager<?, ?, ?, ?, ?> manager, Collection<? extends ExternalProjectSettings> settings) {
      try {
         if (project != null && !project.isDisposed() && settings != null) {
            studentLinks(project).loaded(pathsOf(settings));
         }
      } catch (Exception e) {
         Failures.logUnlessCancelled(log(), "Gradle: load of " + settings + " not handled", e);
      }
   }

   private static void linkedByStudent(Project project, List<String> folders) {
      try {
         if (folders.isEmpty() || project.isDisposed()) {
            return;
         }

         Java2026Workspace workspace = (Java2026Workspace)ApplicationManager.getApplication().getService(Java2026Workspace.class);
         if (workspace != null) {
            for (String folder : folders) {
               workspace.studentLinks(project, folder);
            }
         }
      } catch (Exception e) {
         Failures.logUnlessCancelled(log(), "Gradle: link of " + folders + " by the student not handled", e);
      }
   }

   private static List<String> pathsOf(Collection<? extends ExternalProjectSettings> settings) {
      List<String> paths = new ArrayList<>();

      for (ExternalProjectSettings linked : settings) {
         if (linked != null && linked.getExternalProjectPath() != null) {
            paths.add(linked.getExternalProjectPath());
         }
      }

      return paths;
   }

   private static GradleStudentLinks studentLinks(Project project) {
      GradleStudentLinks links = (GradleStudentLinks)project.getUserData(STUDENT_LINKS);
      if (links != null) {
         return links;
      }

      synchronized (STUDENT_LINKS) {
         links = (GradleStudentLinks)project.getUserData(STUDENT_LINKS);
         if (links == null) {
            links = new GradleStudentLinks();
            project.putUserData(STUDENT_LINKS, links);
         }

         return links;
      }
   }

   private static Logger log() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }
}
