package com.homework.plugin.service;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.client.dto.TaskRunUserSolution;
import com.homework.plugin.client.dto.v2.TaskRunBodyV2;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorCheckFile;
import com.homework.plugin.panel.ConditionPanel;
import com.homework.plugin.service.lang.PartFolderWrite;
import com.homework.plugin.service.lang.SentFile;
import com.homework.plugin.service.lang.SolutionCollector;
import com.homework.plugin.service.lang.SolutionFilesReport;
import com.homework.plugin.service.lang.SolutionFilesUnreadable;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.synchronizer.SynchronizeManager;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.FileProtocolTexts;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.BusyFlag;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.SafeCallback;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class TaskValidationService {
   private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   private final BusyFlag validationInProgress = new BusyFlag();
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final AtomicLong validationGeneration = new AtomicLong();
   private volatile long cancelledGeneration = -1L;
   private volatile long lastEndedMillis;

   public void cancelWaiting() {
      if (this.validationInProgress.isBusy()) {
         long cancelled = this.validationGeneration.get();
         this.LOG.log(Level.INFO, "The student stopped waiting for validation #" + cancelled);
         this.cancelledGeneration = cancelled;
         this.stopAnimationQuietly();
      }
   }

   public void validateTask(Task task) {
      this.validateTask(task, "ide");
   }

   private void validateTask(Task task, String startedBy) {
      if (Objects.isNull(task)) {
         this.LOG.log(Level.WARNING, "Null task sent to validation");
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         String text = localizer.getString("task.not.selected");
         PluginNotifications.warn(localizer.getString("window.error.title"), text);
      } else {
         this.LOG.log(Level.INFO, "Validation task " + task.getKey());
         long validationTicket = this.validationInProgress.tryAcquire();
         if (validationTicket == 0L) {
            this.LOG.log(Level.INFO, "Validation in progress.");
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            PluginNotifications.inform(localizer.getString("window.error.title"), localizer.getString("task.validation.still.running"));
         } else {
            long generation = this.validationGeneration.incrementAndGet();
            if (((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).warnsOnValidate(task)) {
               LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
               PluginNotifications.warnOnce(
                  "part.validate.solved",
                  texts.getString("part.validate.solved.title"),
                  String.format(texts.getString("part.validate.solved"), HtmlSafeText.escape(task.getTitle()))
               );
            }

            PluginNotifications.expire(PartFolderWrite.offerKey(task.getNormalizedKey()));
            PluginNotifications.expire(FileProtocolTexts.busyOccasion(task.getNormalizedKey()));
            boolean handedOverToThread = false;

            try {
               ApplicationManager.getApplication().runWriteAction(() -> FileDocumentManager.getInstance().saveAllDocuments());
               this.repaintService.getConditionPanel().startLoadingAnimation();
               PluginToolWindowManager.getInstance().showConditionForCheck(generation);
               PluginToolWindowManager.getInstance().showConditionTab();
               Thread validationThread = new Thread(
                  new TaskValidationService.ValidationProcess(task, generation, validationTicket, startedBy), "Validation Thread"
               );
               validationThread.start();
               handedOverToThread = true;
            } finally {
               if (!handedOverToThread) {
                  this.LOG.log(Level.SEVERE, "Validation of " + task.getKey() + " did not start; the button is released");
                  this.releaseAndStopAnimation(validationTicket);
               }
            }
         }
      }
   }

   private void releaseAndStopAnimation(long ticket) {
      this.lastEndedMillis = System.currentTimeMillis();
      this.validationInProgress.release(ticket);
      this.stopAnimationQuietly();
   }

   public boolean isValidating() {
      return this.validationInProgress.isBusy();
   }

   public long lastEndedMillis() {
      return this.lastEndedMillis;
   }

   public boolean validateForMentor(Task task, String startedBy) {
      if (task != null && !this.validationInProgress.isBusy()) {
         long before = this.validationGeneration.get();
         this.validateTask(task, startedBy);
         return this.validationGeneration.get() != before;
      } else {
         return false;
      }
   }

   private void stopAnimationQuietly() {
      try {
         this.repaintService.getConditionPanel().stopLoadingAnimation();
      } catch (Throwable t) {
         this.LOG.log(Level.WARNING, "Cannot stop the loading animation", t);
      }
   }

   static void warnNotSent(Task task, Map<FileProtocolTexts.SendReason, List<String>> named, Logger log) {
      try {
         FileProtocolTexts.staleSendOccasions(task.getKey(), named).forEach(PluginNotifications::expire);
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);

         for (FileProtocolTexts.Notice notice : FileProtocolTexts.sendNotices(task.getKey(), named)) {
            PluginNotifications.warnOnce(
               notice.occasion(),
               localizer.getString(notice.titleKey()),
               String.format(
                  localizer.getString(notice.textKey()),
                  HtmlSafeText.escape(task.getTitle()),
                  FileProtocolTexts.listed(notice.names(), HtmlSafeText::escape, localizer.getString("file.protocol.and.more"))
               )
            );
         }
      } catch (RuntimeException notShown) {
         log.log(Level.INFO, "Not-sent files notice for " + task.getKey() + " is not shown", notShown);
      }
   }

   static List<String> jobNames(List<TaskRunUserSolution.Runner2JobType> jobs) {
      return jobs.stream().map(Enum::name).toList();
   }

   class ValidationProcess implements Runnable {
      private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(TaskFilesService.class);
      private final Task task;
      private final long generation;
      private final long ticket;
      private final String startedBy;

      public ValidationProcess(Task task, long generation, long ticket, String startedBy) {
         this.task = task;
         this.generation = generation;
         this.ticket = ticket;
         this.startedBy = startedBy;
      }

      private CompletableFuture<TaskRunResult> send(
         PluginHttpClient client, TaskRunUserSolution taskRunUserSolution, List<TaskRunUserSolution.Runner2JobType> runnerJobs, MentorCheckFile checkFile
      ) {
         FileProtocolProject.SentTo at = FileProtocolProject.sentTo(TaskValidationService.this.LOG);
         if (FileProtocolProject.sendsV2(at, TaskValidationService.this.LOG)) {
            SolutionCollector.CollectedV2 collected = this.taskFilesService.getTaskFilesV2(this.task);
            TaskValidationService.warnNotSent(
               this.task,
               Map.of(
                  FileProtocolTexts.SendReason.SIZE_LIMIT,
                  collected.sizeLimited(),
                  FileProtocolTexts.SendReason.TOO_BIG,
                  collected.tooBig(),
                  FileProtocolTexts.SendReason.BAD_NAME,
                  collected.badNames(),
                  FileProtocolTexts.SendReason.CASE_PAIR,
                  collected.casePairs(),
                  FileProtocolTexts.SendReason.OVER_BUDGET,
                  collected.overBudget()
               ),
               TaskValidationService.this.LOG
            );
            checkFile.running(TaskValidationService.jobNames(runnerJobs), collected.sent());
            TaskValidationService.this.LOG.log(Level.INFO, String.format("Running task %s on the server (file protocol v2).", this.task.getKey()));
            return client.runV2(
               this.task,
               new TaskRunBodyV2(collected.files(), runnerJobs),
               version -> FileProtocolProject.markAfterRun(version, at, TaskValidationService.this.LOG),
               collected.largest(),
               checkFile::answered
            );
         } else {
            List<String> sizeLimited = new ArrayList<>();
            List<SentFile> sent = new ArrayList<>();
            taskRunUserSolution.files = this.taskFilesService.getTaskFileInfos(this.task, sizeLimited::addAll, sent::addAll);
            TaskValidationService.warnNotSent(this.task, Map.of(FileProtocolTexts.SendReason.SIZE_LIMIT, sizeLimited), TaskValidationService.this.LOG);
            checkFile.running(TaskValidationService.jobNames(runnerJobs), sent);
            TaskValidationService.this.LOG.log(Level.INFO, String.format("Running task %s on the server.", this.task.getKey()));
            return client.run(this.task, taskRunUserSolution, checkFile::answered);
         }
      }

      @Override
      public void run() {
         boolean handedOverToHandler = false;
         MentorCheckFile checkFile = MentorCheckFile.start(this.task, this.startedBy, TaskValidationService.this.LOG);

         try {
            PluginHttpClient client = PluginHttpClient.getInstance();
            TaskRunUserSolution taskRunUserSolution = new TaskRunUserSolution();
            List<TaskRunUserSolution.Runner2JobType> runnerJobs = new ArrayList<>();
            runnerJobs.add(TaskRunUserSolution.Runner2JobType.VALIDATE);
            taskRunUserSolution.jobTypes = runnerJobs;
            OpenWorkbookWarning.beforeSending(this.task, this.taskFilesService.getTaskFilesRootPath(this.task), TaskValidationService.this.LOG);
            CompletableFuture<TaskRunResult> runResult = this.send(client, taskRunUserSolution, runnerJobs, checkFile);
            if (!Objects.isNull(runResult)) {
               TaskValidationService.this.LOG.log(Level.INFO, String.format("Run result for task %s received.", this.task.getKey()));
               runResult.whenComplete(
                  SafeCallback.guarded(
                     "validation result for " + this.task.getKey(),
                     TaskValidationService.this.LOG,
                     (taskRunResult, throwable) -> {
                        try {
                           if (Objects.nonNull(throwable)) {
                              TaskValidationService.this.LOG
                                 .log(Level.SEVERE, String.format("Error while running solution %s on server.", this.task.getKey()), throwable);
                              checkFile.notAnswered("network");
                              LocalizationService localizerx = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
                              String textx = localizerx.getString("task.validation.error");
                              PluginNotifications.warn(localizerx.getString("window.error.title"), textx);
                              return;
                           }

                           if (Objects.nonNull(taskRunResult)
                              && Objects.nonNull(taskRunResult.validationResult)
                              && Boolean.TRUE.equals(taskRunResult.validationResult.validationStatus)) {
                              SynchronizeManager.getInstance().synchronizeTasksAsync(this.task);
                           }
                        } finally {
                           TaskValidationService.this.releaseAndStopAnimation(this.ticket);
                           PluginToolWindowManager.getInstance()
                              .markConditionForCheck(this.generation, throwable == null ? ConditionReveal.mark(taskRunResult) : ConditionReveal.Mark.NONE);
                        }

                        if (Objects.nonNull(taskRunResult)) {
                           ConditionPanel conditionPanel = TaskValidationService.this.repaintService.getConditionPanel();
                           if (Objects.isNull(conditionPanel)) {
                              TaskValidationService.this.LOG
                                 .log(
                                    Level.WARNING, "Condition panel is not registered yet; the verdict for " + this.task.getKey() + " has nowhere to be shown"
                                 );
                           } else if (TaskValidationService.this.cancelledGeneration == this.generation) {
                              TaskValidationService.this.LOG
                                 .log(
                                    Level.INFO,
                                    "Validation result for "
                                       + this.task.getKey()
                                       + " arrived after the student stopped waiting; counting it without the animation"
                                 );
                              conditionPanel.applyValidationOutcomeOnly(taskRunResult, this.task);
                           } else {
                              conditionPanel.animateValidationResult(taskRunResult, this.task);
                           }
                        }
                     }
                  )
               );
               handedOverToHandler = true;
               return;
            }

            TaskValidationService.this.LOG.log(Level.SEVERE, String.format("Run result for task %s is null.", this.task.getKey()));
            checkFile.notAnswered("not_sent");
         } catch (SolutionFilesUnreadable unreadable) {
            TaskValidationService.this.LOG.log(Level.WARNING, SolutionFilesReport.cancelled(this.task.getKey(), unreadable.getRelativePath()), unreadable);
            checkFile.notAnswered("files_unreadable");
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            String text = String.format(localizer.getString("task.files.unreadable"), unreadable.getRelativePath());
            ApplicationManager.getApplication()
               .invokeLater(() -> PluginNotifications.warn(localizer.getString("window.error.title"), text), PluginUnload.EXPIRED);
            return;
         } catch (Throwable t) {
            TaskValidationService.this.LOG.log(Level.SEVERE, String.format("Cannot send solution for task %s", this.task.getKey()), t);
            if (!handedOverToHandler) {
               checkFile.notAnswered("not_sent");
            }

            return;
         } finally {
            if (!handedOverToHandler) {
               TaskValidationService.this.releaseAndStopAnimation(this.ticket);
            }
         }
      }
   }
}
