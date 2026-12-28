package com.homework.plugin.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homework.plugin.client.dto.TaskErrorResult;
import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.ui.RunTexts;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.progress.ProcessCanceledException;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RunResultHandler {
   private final Task task;
   private final RunResultHandler.VersionListener versionListener;
   private final List<RunTexts.Sent> largest;
   private final RunResultHandler.AnswerListener answerListener;
   private static final ObjectMapper MAPPER = PluginHttpClient.lenientMapper();

   public RunResultHandler(Task task) {
      this(task, null);
   }

   public RunResultHandler(Task task, RunResultHandler.VersionListener listener) {
      this(task, listener, List.of());
   }

   public RunResultHandler(Task task, RunResultHandler.VersionListener listener, List<RunTexts.Sent> largest) {
      this(task, listener, largest, null);
   }

   public RunResultHandler(Task task, RunResultHandler.VersionListener listener, List<RunTexts.Sent> largest, RunResultHandler.AnswerListener answers) {
      this.task = task;
      this.versionListener = listener;
      this.largest = largest == null ? List.of() : largest;
      this.answerListener = answers;
   }

   static void tellAnswer(RunResultHandler.AnswerListener answers, int statusCode, String body, Logger log) {
      if (answers != null) {
         try {
            answers.answered(statusCode, body);
         } catch (ProcessCanceledException cancelled) {
            throw cancelled;
         } catch (RuntimeException e) {
            log.log(Level.INFO, "The answer is not passed on to the mentor check file: " + e);
         }
      }
   }

   static Integer versionAfter(boolean answered, Integer field) {
      if (!answered) {
         return null;
      } else {
         return field == null ? 1 : field >= 2 ? 2 : field == 1 ? 1 : null;
      }
   }

   static TaskErrorResult readError(String body) throws IOException {
      return (TaskErrorResult)MAPPER.readValue(body, TaskErrorResult.class);
   }

   static TaskRunResult readResult(String body) throws IOException {
      return (TaskRunResult)MAPPER.readValue(body, TaskRunResult.class);
   }

   public TaskRunResult handle(HttpResponse<String> response) {
      Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      tellAnswer(this.answerListener, response.statusCode(), response.body(), LOG);
      boolean answered = false;
      Integer version = null;
      TaskRunResult verdict = null;

      try {
         if (response.statusCode() != 200) {
            RunErrorDecision.Kind byStatus = RunErrorDecision.decideByStatus(response.statusCode());
            TaskErrorResult taskErrorResult = byStatus == null ? readError(response.body()) : new TaskErrorResult();
            RunErrorDecision.Kind kind = byStatus != null ? byStatus : RunErrorDecision.decideAnswered(response.statusCode(), taskErrorResult);
            LOG.log(
               Level.WARNING,
               "Validation failed: "
                  + kind
                  + (
                     byStatus != null
                        ? ", HTTP " + response.statusCode() + " from the gateway, the body is not read"
                        : ", code = "
                           + taskErrorResult.code
                           + ", server said: "
                           + taskErrorResult.message
                           + (taskErrorResult.recommendation == null ? "" : " / " + taskErrorResult.recommendation)
                  )
            );
            String serverText = RunErrorDecision.serverText(taskErrorResult.code, taskErrorResult.message);
            RunTexts.Message message = RunTexts.forKind(
               kind,
               localizer::getString,
               new RunTexts.Context(
                  HtmlSafeText.escape(this.task.getTitle()),
                  TaskProfileRows.forKey(this.task.getKey()).sizeLimitText(),
                  ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("subscriptions.link"),
                  HtmlSafeText.escape(serverText),
                  taskErrorResult,
                  RunTexts.taskFolder(this.task.getKey()),
                  this.largest
               )
            );
            this.showMessageError(message.text(), message.title());
         } else {
            TaskRunResult result = readResult(response.body());
            answered = true;
            version = result.fileProtocolVersion;
            if (result.errorCode != null && !result.errorCode.isBlank()) {
               LOG.log(Level.WARNING, "Task run finished with errorCode : " + result.errorCode);
               this.showMessageError(
                  String.format(localizer.getString("validation.error.timeout"), HtmlSafeText.escape(this.task.getTitle())),
                  localizer.getString("validation.error.timeout.title")
               );
            } else {
               verdict = result;
            }
         }
      } catch (Exception e) {
         LOG.log(Level.SEVERE, "Error while handling RunResult : ", e);
         this.showMessageError(
            String.format(localizer.getString("validation.error.unknown"), HtmlSafeText.escape(this.task.getTitle())),
            localizer.getString("validation.error.unknown.title")
         );
         verdict = null;
      }

      tellVersion(this.versionListener, answered, version, LOG);
      return verdict;
   }

   static void tellVersion(RunResultHandler.VersionListener versionListener, boolean answered, Integer field, Logger log) {
      Integer version = versionAfter(answered, field);
      if (versionListener != null && version != null) {
         try {
            versionListener.versionAnswered(version);
         } catch (ProcessCanceledException cancelled) {
            throw cancelled;
         } catch (RuntimeException e) {
            log.log(Level.INFO, "File protocol version after the run answer is not written: " + e);
         }
      }
   }

   private void showMessageError(String message, String title) {
      ApplicationManager.getApplication().invokeLater(() -> {
         ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).cancelActivePopup();
         PluginNotifications.warn(title, message);
      }, PluginUnload.EXPIRED);
   }

   @FunctionalInterface
   public interface AnswerListener {
      void answered(int var1, String var2);
   }

   @FunctionalInterface
   public interface VersionListener {
      void versionAnswered(int var1);
   }
}
