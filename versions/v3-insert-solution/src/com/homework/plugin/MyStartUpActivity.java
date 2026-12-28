package com.homework.plugin;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorAnnounce;
import com.homework.plugin.northpanel.NorthPanelVisualisationMode;
import com.homework.plugin.service.AuthenticationService;
import com.homework.plugin.service.AutoLoginService;
import com.homework.plugin.service.CourseToolsNotice;
import com.homework.plugin.service.CourseVcsFiles;
import com.homework.plugin.service.IdeaInterfaceService;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.PluginToolWindowManager;
import com.homework.plugin.service.TaskGitRootsSync;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.UserSettingsService;
import com.homework.plugin.service.lang.SdkService;
import com.homework.plugin.service.synchronizer.SynchronizeManager;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import java.util.logging.Level;
import java.util.logging.Logger;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MyStartUpActivity implements ProjectActivity {
   public void runActivity(@NotNull Project project) {
      Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
      LOG.log(Level.INFO, String.format("Startup activity for project %s ...", project.getName()));
      PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
      PluginProjectService pluginProjectService = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
      IdeaInterfaceService ideaInterfaceService = (IdeaInterfaceService)ApplicationManager.getApplication().getService(IdeaInterfaceService.class);
      AuthenticationService authenticationService = (AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class);
      SynchronizeManager synchronizeManager = SynchronizeManager.getInstance();
      LOG.log(Level.INFO, String.format("Startup activity for project %s ...", project.getName()));
      if (pluginProjectService.isCurrentProjectEqualToNeeded(project)) {
         pluginRegistry.setCurrentProject(project);
         CourseVcsFiles.fixOpenProject(project, LOG);
         TaskGitRootsSync.projectOpened(project, LOG);
      }

      boolean loggedInJustNow = ((AutoLoginService)ApplicationManager.getApplication().getService(AutoLoginService.class)).tryLogin();
      ApplicationManager.getApplication()
         .invokeLater(
            () -> {
               if (loggedInJustNow) {
                  ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class))
                     .setCurrentVisualisationMode(NorthPanelVisualisationMode.TASK_SELECTION);
                  pluginProjectService.prepareProjectOrOfferToOpen();
               }

               ideaInterfaceService.setUpPluginInterface(pluginProjectService.isCurrentProjectEqualToNeeded(project));
               if (loggedInJustNow) {
                  authenticationService.userInfoRefreshed();
               }

               LOG.log(Level.INFO, "isAuthenticated : " + authenticationService.isAuthenticated());
               if (authenticationService.isAuthenticated()) {
                  LOG.log(Level.INFO, "isCurrentProjectEqualToNeeded : " + pluginProjectService.isCurrentProjectEqualToNeeded(project));
                  if (pluginProjectService.isCurrentProjectEqualToNeeded(project)) {
                     synchronizeManager.startSynchronizers();
                     CourseToolsNotice.get().checkCourse(project);
                     SdkService sdkService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
                        .getService(SdkService.class);
                     if (sdkService != null) {
                        sdkService.checkGameEngine(project);
                        if (!loggedInJustNow) {
                           sdkService.recheckCourseJdk(project);
                        }
                     }
                  }

                  if (!loggedInJustNow
                     && ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class)).getUserSettings().isNoviceMode()
                     && !pluginProjectService.isCurrentProjectEqualToNeeded(project)) {
                     ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).cancelActivePopup();
                     pluginProjectService.prepareProjectOrOfferToOpen();
                  }

                  LOG.log(Level.INFO, "Starting tool window initiation");

                  try {
                     if (pluginProjectService.isCurrentProjectEqualToNeeded(project)) {
                        PluginToolWindowManager.getInstance().initiateToolWindows();
                     }
                  } catch (Exception e) {
                     LOG.log(Level.SEVERE, "Error during tool window initiation", e);
                  }
               }
            },
            PluginUnload.EXPIRED
         );
      MentorAnnounce.refreshLater();
   }

   @Nullable
   public Object execute(@NotNull Project project, @NotNull Continuation<? super Unit> continuation) {
      this.runActivity(project);
      return null;
   }
}
