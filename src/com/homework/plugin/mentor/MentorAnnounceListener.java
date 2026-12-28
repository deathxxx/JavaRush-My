package com.homework.plugin.mentor;

import com.intellij.ide.AppLifecycleListener;
import com.intellij.openapi.application.ApplicationActivationListener;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectCloseListener;
import com.intellij.openapi.wm.IdeFrame;
import org.jetbrains.annotations.NotNull;

public final class MentorAnnounceListener implements ApplicationActivationListener, ProjectCloseListener, AppLifecycleListener {
   public void applicationActivated(@NotNull IdeFrame ideFrame) {
      MentorAnnounce.activated();
   }

   public void projectClosed(@NotNull Project project) {
      MentorAnnounce.refreshLater();
   }

   public void appWillBeClosed(boolean isRestart) {
      MentorAnnounce.closing();
   }
}
