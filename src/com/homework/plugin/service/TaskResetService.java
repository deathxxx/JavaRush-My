package com.homework.plugin.service;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.LinkDownload;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.synchronizer.SynchronizeManager;
import com.homework.plugin.task.PartsByStatus;
import com.homework.plugin.task.ResetOutcome;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskStatus;
import com.homework.plugin.ui.FileProtocolTexts;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.ui.Messages;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class TaskResetService {
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   public void resetTask(Task task) {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      int resetTask = Messages.showYesNoDialog(
         String.format(localizer.getString("task.reset.warning"), HtmlSafeText.escape(task.getTitle())),
         localizer.getString("task.reset.title"),
         localizer.getString("button.yes"),
         localizer.getString("button.no"),
         Messages.getWarningIcon()
      );
      if (resetTask == 0) {
         TaskStatus statusBefore = task.getTaskStatus();
         boolean statusWillChange = ResetOutcome.resetsStatus(task.getKey());
         boolean[] answered = new boolean[1];
         TaskStatus[] statusAfter = new TaskStatus[1];
         Runnable request = () -> {
            answered[0] = PluginHttpClient.getInstance().resetTask(task.getKey());
            if (answered[0] && statusWillChange) {
               statusAfter[0] = PluginHttpClient.getInstance().taskStatusOrNull(task.getKey());
            }
         };
         if (ApplicationManager.getApplication().isDispatchThread()) {
            ProgressManager.getInstance()
               .runProcessWithProgressSynchronously(
                  request,
                  localizer.getString("task.reset.title"),
                  false,
                  ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject()
               );
         } else {
            request.run();
         }

         boolean result = answered[0];
         if (!result) {
            PluginNotifications.warn(localizer.getString("window.error.title"), localizer.getString("task.reset.error"));
            return;
         }

         if (!ResetOutcome.succeeded(task.getKey(), statusBefore, statusAfter[0])) {
            this.LOG
               .log(
                  Level.WARNING,
                  "Task reset was reported as successful, but the status of " + task.getKey() + " is still " + statusAfter[0] + " — files left untouched"
               );
            PluginNotifications.warn(localizer.getString("task.reset.title"), localizer.getString("task.reset.not.applied"));
            return;
         }

         ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).partsResetOnServer(task.getKey());
         finishLocally(
            () -> this.clearOldTask(task),
            () -> this.reopenTask(task, localizer),
            () -> PluginNotifications.warn(localizer.getString("window.error.title"), localizer.getString("task.reset.error")),
            this.LOG,
            "Task reset: " + task.getKey() + " is reset on the server, but its old files were not cleared"
         );
      }
   }

   static void finishLocally(BooleanSupplier clear, Runnable reopen, Runnable sayNotFinished, Logger log, String failure) {
      boolean cleared;
      try {
         cleared = clear.getAsBoolean();
      } catch (Exception unexpected) {
         Failures.logUnlessCancelled(log, failure, unexpected);
         com.intellij.openapi.diagnostic.Logger.getInstance(TaskResetService.class).error(failure, unexpected);
         sayNotFinished.run();
         return;
      }

      if (!cleared) {
         sayNotFinished.run();
      } else {
         reopen.run();
      }
   }

   private boolean clearOldTask(Task task) {
      PluginRegistry registry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
      TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(TaskFilesService.class);
      taskFilesService.getAllFilesForTask(task).forEach(virtualFile -> {
         if (FileEditorManager.getInstance(registry.getCurrentProject()).isFileOpen(virtualFile)) {
            FileEditorManager.getInstance(registry.getCurrentProject()).closeFile(virtualFile);
         }
      });
      LinkDownload.raise(taskFilesService.getTaskFilesRootPath(task));
      FileProtocolTexts.busyOccasions(task.getNormalizedKey()).forEach(PluginNotifications::expire);
      boolean isDeleted = taskFilesService.deleteTaskFiles(task);
      if (!isDeleted) {
         return false;
      }

      ((BigTasksService)ApplicationManager.getApplication().getService(BigTasksService.class)).forgetDownloaded(task);
      this.LOG.log(Level.INFO, "Task reset: " + task.getKey() + " — refreshing task statuses right away");
      SynchronizeManager.getInstance().synchronizeTasksNow("task reset");
      return true;
   }

   private void reopenTask(Task task, LocalizationService localizer) {
      TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
      taskDispatcher.taskSelected(task, PartsByStatus.Route.RESET);
      ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).repaintTaskFileTree();
      PluginNotifications.inform(
         localizer.getString("task.reset.title"), String.format(localizer.getString("task.reset.success"), HtmlSafeText.escape(task.getTitle()))
      );
   }
}
