package com.homework.plugin.pro;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.NorthPanelVisualisationMode;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.ProjectBackup;
import com.homework.plugin.service.ProjectTemplate;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.lang.SdkService;
import com.homework.plugin.task.RestoreChoice;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ex.ProjectManagerEx;
import com.intellij.openapi.projectRoots.ProjectJdkTable;
import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.ui.Messages;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.ImageIcon;
import org.apache.commons.io.FileUtils;
import org.jetbrains.annotations.NotNull;

public class RestoreProjectAction extends PluginAction {
   public RestoreProjectAction() {
      this.outliveClosedProjects();
   }

   public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      boolean twoSteps = RestoreChoice.enabled();
      int answer = twoSteps
         ? Messages.showYesNoCancelDialog(
            localizer.getString("project.restore.choice"),
            localizer.getString("project.restore"),
            localizer.getString("project.restore.repair"),
            localizer.getString("project.restore.rebuild"),
            localizer.getString("project.restore.cancel"),
            new ImageIcon(PluginImageUtil.getNorthPanelLogo())
         )
         : Messages.showYesNoDialog(
            localizer.getString("project.restore.question"),
            localizer.getString("project.restore"),
            localizer.getString("button.yes"),
            localizer.getString("button.no"),
            new ImageIcon(PluginImageUtil.getNorthPanelLogo())
         );
      RestoreChoice.Mode mode = RestoreChoice.choose(twoSteps, answer);
      if (mode != RestoreChoice.Mode.NONE) {
         Logger logger = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
         PluginProjectService checkService = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
         if (!checkService.isStudentKnown()) {
            logger.log(Level.WARNING, "Restore project structure refused: the student is not identified yet");
            PluginNotifications.warn(localizer.getString("project.restore"), localizer.getString("project.restore.no.student"));
         } else {
            logger.log(Level.INFO, "Restore project structure started: " + mode);
            RestoreSequence.Result result = RestoreSequence.run(mode, new RestoreProjectAction.IdeSteps(logger), logger);
            RestoreSequence.Notice notice = RestoreSequence.notice(result);
            if (notice != null) {
               logger.log(
                  result.outcome() == RestoreSequence.Outcome.FAILED ? Level.SEVERE : Level.INFO,
                  "Restore project structure finished: " + result.outcome() + ", copy: " + result.copy()
               );
               show(notice);
            }
         }
      }
   }

   private static void show(RestoreSequence.Notice notice) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      String text = notice.argument() == null
         ? localizer.getString(notice.key())
         : String.format(localizer.getString(notice.key()), HtmlSafeText.escape(notice.argument()));
      if (notice.warning()) {
         PluginNotifications.warn(localizer.getString("project.restore"), text);
      } else {
         PluginNotifications.inform(localizer.getString("project.restore"), text);
      }
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation().setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.restore"));
   }

   private static final class IdeSteps implements RestoreSequence.Steps {
      private final Logger logger;
      private Project course;

      IdeSteps(Logger logger) {
         this.logger = logger;
      }

      @Override
      public void leaveCurrentTask() {
         PluginRegistry registry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
         this.course = registry.getCurrentProject();
         registry.setCurrentProject(null);
         ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).setCurrentTask(null);
         ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class))
            .setCurrentVisualisationMode(NorthPanelVisualisationMode.TASK_SELECTION);
      }

      @Override
      public boolean closeAllProjects() {
         return ProjectManagerEx.getInstanceEx().closeAndDisposeAllProjects(true);
      }

      @Override
      public void returnToOpenProject() {
         if (this.course != null && !this.course.isDisposed() && this.course.isOpen()) {
            ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).setCurrentProject(this.course);
         }
      }

      @Override
      public ProjectBackup.Moved moveProjectAside() {
         return ProjectBackup.moveAside(projectService().getProjectFilePath(), LocalDateTime.now());
      }

      @Override
      public void rememberCourseSdk() {
         try {
            SdkService sdkService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
               .getService(SdkService.class);
            if (sdkService != null) {
               sdkService.beforeCourseSdkRemoved();
            }
         } catch (Exception failure) {
            Failures.logUnlessCancelled(this.logger, "Error while remembering the course JDK before restoring", failure);
         }
      }

      @Override
      public boolean courseNeedsJdk() {
         return projectService().courseNeedsJdk();
      }

      @Override
      public void removeCourseSdkEntries() {
         String sdkName = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("sdk.name");
         ApplicationManager.getApplication().runWriteAction(() -> {
            ProjectJdkTable table = ProjectJdkTable.getInstance();

            for (Sdk jdk : table.getAllJdks()) {
               if (jdk.getName().equals(sdkName)) {
                  table.removeJdk(jdk);
               }
            }
         });
      }

      @Override
      public void reportToIde(String message, Exception failure) {
         com.intellij.openapi.diagnostic.Logger.getInstance(RestoreProjectAction.class).error(message, failure);
      }

      @Override
      public ProjectTemplate.Repaired repairProjectFiles() {
         return projectService().repairProjectFiles(LocalDateTime.now());
      }

      @Override
      public void deleteProjectDirectory() {
         try {
            FileUtils.deleteDirectory(projectService().getProjectFilePath().toFile());
         } catch (IOException e) {
            this.logger.log(Level.SEVERE, "Error while deleting a project.", e);
         }
      }

      @Override
      public void openCourseProject() {
         projectService().prepareAndInitProject();
      }

      @Override
      public boolean projectDirectoryExists() {
         return Files.isDirectory(projectService().getProjectFilePath());
      }

      @Override
      public void show(RestoreSequence.Notice notice) {
         RestoreProjectAction.show(notice);
      }

      private static PluginProjectService projectService() {
         return (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
      }
   }
}
