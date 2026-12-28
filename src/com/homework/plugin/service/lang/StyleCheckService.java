package com.homework.plugin.service.lang;

import com.homework.plugin.log.PluginLog;
import com.homework.plugin.mentor.MentorStyleFile;
import com.homework.plugin.panel.SwingStyleCheckPanel;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.task.Task;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;
import com.puppycrawl.tools.checkstyle.api.AuditListener;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public interface StyleCheckService {
   void processStyleCheck(Task var1);

   class StyleCheckListener implements AuditListener {
      private final StyleCheckService.StyleCheckResult styleCheckResult = new StyleCheckService.StyleCheckResult();
      private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      private final Task task;
      private int filesChecked;
      private final MentorStyleFile mentorFile;

      public StyleCheckListener(Task task) {
         this(task, MentorStyleFile.NONE);
      }

      public StyleCheckListener(Task task, MentorStyleFile mentorFile) {
         this.task = task;
         this.mentorFile = mentorFile;
      }

      public void auditStarted(AuditEvent event) {
         this.onPanel(panel -> panel.notifyStyleCheckStarted(this.task));
      }

      public void auditFinished(AuditEvent event) {
         this.onPanel(panel -> panel.notifyStyleCheckCompleted(this.task, this.styleCheckResult));

         try {
            this.mentorFile.done(this.styleCheckResult.getErrors(), this.styleCheckResult.getExceptions(), this.filesChecked);
         } catch (RuntimeException | LinkageError var3) {
         }
      }

      private void onPanel(Consumer<SwingStyleCheckPanel> action) {
         ApplicationManager.getApplication().invokeLater(() -> {
            SwingStyleCheckPanel panel = this.repaintService.getStyleCheckPanel();
            if (panel == null) {
               PluginLog.warning("Style check panel is not registered yet; nothing to show for " + this.task.getKey(), null);
            } else {
               action.accept(panel);
            }
         }, PluginUnload.EXPIRED);
      }

      public void fileStarted(AuditEvent event) {
         this.filesChecked++;
      }

      public void fileFinished(AuditEvent event) {
      }

      public void addError(AuditEvent event) {
         this.styleCheckResult.addError(event);
      }

      public void addException(AuditEvent event, Throwable throwable) {
         this.styleCheckResult.addException(event);
      }
   }

   class StyleCheckResult {
      private final List<AuditEvent> errors = new ArrayList<>();
      private final List<AuditEvent> exceptions = new ArrayList<>();

      public void addError(AuditEvent event) {
         this.errors.add(event);
      }

      public void addException(AuditEvent event) {
         this.exceptions.add(event);
      }

      public List<AuditEvent> getErrors() {
         return this.errors;
      }

      public List<AuditEvent> getExceptions() {
         return this.exceptions;
      }
   }
}
