package com.homework.plugin.service;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.ServerUnreachable;
import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.client.dto.TaskRunUserSolution;
import com.homework.plugin.client.dto.publishgame.AppManageInfo;
import com.homework.plugin.client.dto.publishgame.ProjectInfo;
import com.homework.plugin.client.dto.publishgame.VisibilityStatus;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.PublishButton;
import com.homework.plugin.service.lang.SolutionFilesReport;
import com.homework.plugin.service.lang.SolutionFilesUnreadable;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.BusyFlag;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class PublishService {
   private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   private final BusyFlag publishInProgress = new BusyFlag();
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   public void publishTask(Task task) {
      if (Objects.isNull(task)) {
         this.LOG.log(Level.WARNING, "Null task sent to validation");
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         String text = localizer.getString("task.not.selected");
         PluginNotifications.warn(localizer.getString("window.error.title"), text);
      } else {
         this.LOG.log(Level.INFO, "Publish task " + task.getKey());
         if (!PublishButton.shownFor(task)) {
            this.LOG.log(Level.WARNING, "Not a game sent to publish");
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            String text = localizer.getString("publish.not.game");
            PluginNotifications.warn(localizer.getString("window.error.title"), text);
         } else {
            long ticket = this.publishInProgress.tryAcquire();
            if (ticket == 0L) {
               this.LOG.log(Level.INFO, "Publishing in progress.");
            } else {
               boolean handedOverToProcess = false;

               try {
                  ApplicationManager.getApplication().runWriteAction(() -> FileDocumentManager.getInstance().saveAllDocuments());
                  ProgressManager.getInstance()
                     .runProcessWithProgressSynchronously(
                        new PublishService.PublishProcess(task),
                        "Publishing the Game " + task.getTitle(),
                        false,
                        ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject()
                     );
                  handedOverToProcess = true;
               } finally {
                  if (!handedOverToProcess) {
                     this.LOG.log(Level.SEVERE, "Publishing of " + task.getKey() + " did not start; the button is released");
                  }

                  this.publishInProgress.release(ticket);
               }
            }
         }
      }
   }

   class PublishProcess implements Runnable {
      private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(TaskFilesService.class);
      private final Task task;

      public PublishProcess(Task task) {
         this.task = task;
      }

      @Override
      public void run() {
         PluginHttpClient client = PluginHttpClient.getInstance();
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         ProgressIndicator progressIndicator = ProgressManager.getInstance().getProgressIndicator();
         progressIndicator.setFraction(0.15);
         progressIndicator.setText(localizer.getString("publish.progress.title"));
         progressIndicator.setText2(localizer.getString("publish.progress.project"));

         ProjectInfo projectInfo;
         try {
            projectInfo = client.getProjectInfo(this.task.getKey());
         } catch (ServerUnreachable unreachable) {
            PublishService.this.LOG.log(Level.WARNING, "Cannot publish " + this.task.getKey() + ": the server is unreachable", unreachable);
            String text = localizer.getString("publish.no.connection");
            ApplicationManager.getApplication()
               .invokeLater(() -> PluginNotifications.warn(localizer.getString("window.error.title"), text), PluginUnload.EXPIRED);
            return;
         }

         if (projectInfo == null) {
            PublishService.this.LOG.log(Level.WARNING, "ProjectInfo is null");
            String text = String.format(localizer.getString("publish.no.key"), this.task.getKey());
            ApplicationManager.getApplication()
               .invokeLater(() -> PluginNotifications.warn(localizer.getString("window.error.title"), text), PluginUnload.EXPIRED);
         } else {
            progressIndicator.setFraction(0.3);
            progressIndicator.setText(localizer.getString("publish.progress.title"));
            progressIndicator.setText2(localizer.getString("publish.progress.solution"));
            if (projectInfo.tasksCompleted != null && projectInfo.tasksCompleted >= projectInfo.tasksTotal) {
               progressIndicator.setFraction(0.5);
               progressIndicator.setText(localizer.getString("publish.progress.title"));
               progressIndicator.setText2(localizer.getString("publish.progress.compile"));
               TaskRunUserSolution taskRunUserSolution = new TaskRunUserSolution();
               List<TaskRunUserSolution.Runner2JobType> runnerJobs = new ArrayList<>();
               runnerJobs.add(TaskRunUserSolution.Runner2JobType.COMPILE);
               taskRunUserSolution.jobTypes = runnerJobs;

               try {
                  taskRunUserSolution.files = this.taskFilesService.getTaskFileInfos(this.task);
               } catch (SolutionFilesUnreadable unreadable) {
                  PublishService.this.LOG.log(Level.WARNING, SolutionFilesReport.cancelled(this.task.getKey(), unreadable.getRelativePath()), unreadable);
                  String text = String.format(localizer.getString("task.files.unreadable"), unreadable.getRelativePath());
                  ApplicationManager.getApplication()
                     .invokeLater(() -> PluginNotifications.warn(localizer.getString("window.error.title"), text), PluginUnload.EXPIRED);
                  return;
               }

               CompletableFuture<TaskRunResult> compile = client.run(this.task, taskRunUserSolution, null);
               PublishOutcome outcome;
               if (compile == null) {
                  PublishService.this.LOG.log(Level.WARNING, String.format("Compile request for game %s was not sent", this.task.getKey()));
                  outcome = PublishOutcome.NO_ANSWER;
               } else {
                  try {
                     TaskRunResult taskRunResult = compile.get(90L, TimeUnit.SECONDS);
                     outcome = PublishOutcome.of(taskRunResult);
                     if (outcome != PublishOutcome.READY) {
                        PublishService.this.LOG
                           .log(
                              Level.WARNING,
                              String.format(
                                 "Game %s is not ready to publish: %s, server error code %s",
                                 this.task.getKey(),
                                 outcome,
                                 taskRunResult == null ? "none" : taskRunResult.errorCode
                              )
                           );
                     }
                  } catch (Exception e) {
                     PublishService.this.LOG.log(Level.WARNING, String.format("Waiting for the game %s to compile failed", this.task.getKey()), e);
                     outcome = PublishOutcome.NO_ANSWER;
                  }
               }

               if (outcome != PublishOutcome.READY) {
                  String text = outcome == PublishOutcome.PREMIUM_REQUIRED
                     ? String.format(
                        localizer.getString(outcome.messageKey()),
                        HtmlSafeText.escape(this.task.getTitle()),
                        ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
                           .getProperty("subscriptions.link")
                     )
                     : localizer.getString(outcome.messageKey());
                  ApplicationManager.getApplication()
                     .invokeLater(() -> PluginNotifications.warn(localizer.getString("window.error.title"), text), PluginUnload.EXPIRED);
               } else {
                  progressIndicator.setFraction(0.7);
                  progressIndicator.setText(localizer.getString("publish.progress.title"));
                  progressIndicator.setText2(localizer.getString("publish.progress.upload"));
                  AppManageInfo appManageInfo = new AppManageInfo();
                  appManageInfo.taskKey = this.task.getKey();
                  appManageInfo.visibilityStatus = VisibilityStatus.PUBLIC;
                  boolean result = client.publish(appManageInfo);
                  progressIndicator.setFraction(0.95);
                  progressIndicator.setText(localizer.getString("publish.progress.title"));
                  progressIndicator.setText2(localizer.getString("publish.progress.upload"));
                  if (result) {
                     PublishService.this.LOG.log(Level.INFO, String.format("Game %s was published on the server", this.task.getKey()));
                     String text = localizer.getString("publish.completed");
                     ApplicationManager.getApplication()
                        .invokeLater(
                           () -> PluginNotifications.inform("Publish Completed", String.format(text, HtmlSafeText.escape(this.task.getTitle()))),
                           PluginUnload.EXPIRED
                        );
                  } else {
                     PublishService.this.LOG.log(Level.WARNING, String.format("Game %s was not published on the server", this.task.getKey()));
                     String text = localizer.getString("publish.failed");
                     ApplicationManager.getApplication()
                        .invokeLater(
                           () -> PluginNotifications.warn(
                              localizer.getString("window.error.title"), String.format(text, HtmlSafeText.escape(this.task.getTitle()))
                           ),
                           PluginUnload.EXPIRED
                        );
                  }
               }
            } else {
               PublishService.this.LOG.log(Level.WARNING, "Game can't be published, because it's not completed");
               String text = localizer.getString("publish.not.finished");
               ApplicationManager.getApplication()
                  .invokeLater(() -> PluginNotifications.warn(localizer.getString("window.error.title"), text), PluginUnload.EXPIRED);
            }
         }
      }
   }
}
