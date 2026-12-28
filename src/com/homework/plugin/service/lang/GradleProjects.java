package com.homework.plugin.service.lang;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import java.util.Set;

public interface GradleProjects {
   String LINK_ACTION_ID = "Gradle.ImportExternalProject";

   static GradleProjects get() {
      return (GradleProjects)ApplicationManager.getApplication().getService(GradleProjects.class);
   }

   boolean isLinked(Project var1, String var2);

   Set<String> linkedFolders(Project var1);

   boolean isLinking(Project var1, String var2);

   Set<String> linkingFolders(Project var1);

   long linkingAgeMillis(Project var1, String var2);

   boolean link(Project var1, VirtualFile var2, boolean var3);

   void linkEnded(Project var1, String var2);

   void linkFailed(Project var1, String var2);

   void importEnded(Project var1, String var2);

   boolean isLinkLapsed(Project var1, String var2);

   void linkStarted(Project var1, String var2);

   Set<String> linkedThisRun(Project var1);

   Set<String> stalledThisRun(Project var1);

   boolean unlink(Project var1, String var2);

   Set<String> unlinkFailedThisRun(Project var1);

   Set<String> withProjectData(Project var1);
}
