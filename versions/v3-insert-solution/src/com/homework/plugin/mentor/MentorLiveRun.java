package com.homework.plugin.mentor;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.util.PluginUnload;
import com.intellij.execution.console.LanguageConsoleView;
import com.intellij.execution.impl.ConsoleViewImpl;
import com.intellij.execution.process.BaseProcessHandler;
import com.intellij.execution.process.ProcessHandler;
import com.intellij.execution.ui.ConsoleView;
import com.intellij.execution.ui.ConsoleViewContentType;
import com.intellij.execution.ui.ObservableConsoleView;
import com.intellij.execution.ui.RunContentDescriptor;
import com.intellij.execution.ui.RunContentManager;
import com.intellij.execution.ui.ObservableConsoleView.ChangeListener;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.EditorKind;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Disposer;
import com.intellij.terminal.TerminalExecutionConsole;
import com.intellij.util.concurrency.AppExecutorUtil;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import org.jetbrains.annotations.NotNull;

final class MentorLiveRun {
   private final Project project;
   private final ProcessHandler handler;
   private final RunContentDescriptor hint;
   private final MentorRunFile file;
   private final OutputCapture stdout = new OutputCapture();
   private final OutputCapture stderr = new OutputCapture();
   private final OutputCapture console = new OutputCapture(262144, 262144);
   private final ConsoleInput.Log input = new ConsoleInput.Log();
   private final Object lock = new Object();
   private String prompt = "";
   private Instant outputAt;
   private long lastChange;
   private long lastRunWrite;
   private long lastOutputWrite;
   private boolean runDirty;
   private boolean outputDirty;
   private boolean scheduled;
   private boolean finished;
   private ScheduledFuture<?> pendingWrite;
   private volatile Disposable listening;
   private boolean heard;
   private boolean relistened;
   private boolean sending;
   static final String BUILD_VIEW = "com.intellij.build.BuildView";

   MentorLiveRun(Project project, ProcessHandler handler, RunContentDescriptor hint, MentorRunFile file) {
      this.project = project;
      this.handler = handler;
      this.hint = hint;
      this.file = file;
   }

   ProcessHandler handler() {
      return this.handler;
   }

   void started() {
      this.file.started();
      this.later(() -> this.listen(false));
   }

   void output(String text, boolean toStdout) {
      (toStdout ? this.stdout : this.stderr).append(text);
      this.console.append(text);
      boolean firstOutput;
      synchronized (this.lock) {
         firstOutput = this.outputAt == null;
         this.prompt = ConsoleInput.promptAfter(this.prompt, text);
         this.outputAt = Instant.now();
         this.changed();
      }

      if (firstOutput) {
         this.later(() -> {
            if (!this.heard) {
               this.listen(true);
            }
         });
      }
   }

   void done(int exitCode) {
      synchronized (this.lock) {
         this.finished = true;
         if (this.pendingWrite != null) {
            this.pendingWrite.cancel(false);
         }
      }

      RunRecord.Live live = this.live();
      String text = RunRecord.consoleText(this.console.snapshot());
      ApplicationManager.getApplication().executeOnPooledThread(() -> this.file.done(exitCode, live, text));
      this.stopListening();
   }

   void stop() {
      synchronized (this.lock) {
         this.finished = true;
         if (this.pendingWrite != null) {
            this.pendingWrite.cancel(false);
         }
      }

      this.stopListening();
   }

   String send(String text) {
      if (!this.handler.isProcessTerminated() && !this.isFinished()) {
         String normalized = ConsoleInput.normalize(text);
         List<String> lines = ConsoleInput.linesOf(normalized);
         ConsoleView view = this.consoleView();
         ConsoleViewImpl impl = view instanceof TerminalExecutionConsole ? null : this.consoleImpl(view);
         if (impl != null && impl.getEditor() != null) {
            Editor editor = impl.getEditor();
            impl.flushDeferredText();
            if (!ConsoleInput.pending(editor.getDocument().getCharsSequence(), this.prompt()).isEmpty()) {
               return "BUSY";
            }

            editor.getCaretModel().moveToOffset(editor.getDocument().getTextLength());
            this.sending = true;

            try {
               impl.print(normalized, ConsoleViewContentType.USER_INPUT);
               impl.flushDeferredText();
            } finally {
               this.sending = false;
            }

            this.entered(lines, "api", true);
            return "SENT";
         } else {
            OutputStream stdin = this.handler.getProcessInput();
            if (stdin == null) {
               log("Mentor input: the run has no process input (" + this.handler.getClass().getName() + ")");
               return withoutStdin(this.handler.isProcessTerminated());
            }

            boolean terminal = view instanceof TerminalExecutionConsole;
            Charset charset = this.handler instanceof BaseProcessHandler<?> base && base.getCharset() != null ? base.getCharset() : StandardCharsets.UTF_8;
            byte[] bytes = (terminal ? normalized.replace('\n', '\r') : normalized).getBytes(charset);
            ApplicationManager.getApplication().executeOnPooledThread(() -> {
               try {
                  stdin.write(bytes);
                  stdin.flush();
               } catch (IOException | RuntimeException e) {
                  log("Mentor input is not written to the process: " + e);
               }
            });
            if (!terminal && view != null) {
               view.print(normalized, ConsoleViewContentType.SYSTEM_OUTPUT);
            }

            this.entered(lines, "api", !terminal);
            return "SENT";
         }
      } else {
         return "NO_RUN";
      }
   }

   static String withoutStdin(boolean terminated) {
      return terminated ? "NO_RUN" : "NO_INPUT";
   }

   private boolean isFinished() {
      synchronized (this.lock) {
         return this.finished;
      }
   }

   private String prompt() {
      synchronized (this.lock) {
         return this.prompt;
      }
   }

   private void entered(List<String> lines, String by, boolean toConsole) {
      if (!lines.isEmpty()) {
         Instant now = Instant.now();

         for (String line : lines) {
            this.input.add(now, by, line);
            if (toConsole) {
               this.console.append(line + "\n");
            }
         }

         synchronized (this.lock) {
            this.prompt = "";
            this.changed();
         }
      }
   }

   private void changed() {
      long now = System.currentTimeMillis();
      this.lastChange = now;
      this.runDirty = true;
      this.outputDirty = true;
      this.schedule(LiveWrites.delay(now, this.lastRunWrite));
   }

   private void schedule(long delayMs) {
      if (!this.scheduled && !this.finished) {
         this.scheduled = true;
         this.pendingWrite = AppExecutorUtil.getAppScheduledExecutorService().schedule(this::write, delayMs, TimeUnit.MILLISECONDS);
      }
   }

   private void write() {
      try {
         LiveWrites.Plan plan;
         synchronized (this.lock) {
            this.scheduled = false;
            if (this.finished || PluginUnload.unloading()) {
               return;
            }

            long now = System.currentTimeMillis();
            plan = LiveWrites.plan(this.runDirty, this.outputDirty, now, this.lastOutputWrite, this.lastChange);
            if (plan.run()) {
               this.runDirty = false;
               this.lastRunWrite = now;
            }

            if (plan.output()) {
               this.outputDirty = false;
               this.lastOutputWrite = now;
            }
         }

         this.file.progress(plan.run() ? this.live() : null, plan.output() ? RunRecord.consoleText(this.console.snapshot()) : null);
         if (plan.again()) {
            synchronized (this.lock) {
               this.schedule(1000L);
            }
         }
      } catch (RuntimeException | LinkageError e) {
         log("Mentor run file is not updated: " + e);
      }
   }

   private RunRecord.Live live() {
      Instant at;
      synchronized (this.lock) {
         at = this.outputAt;
      }

      return new RunRecord.Live(this.stdout.snapshot(), this.stderr.snapshot(), at, this.input.lines(), this.input.truncated());
   }

   private void listen(boolean again) {
      if (!this.isFinished() && !this.project.isDisposed() && (!again || !this.relistened) && (again || this.listening == null)) {
         final ConsoleView view = this.consoleView();
         if (view instanceof ObservableConsoleView observable) {
            if (again) {
               this.relistened = true;
            }

            this.stopListening();
            Disposable scope = Disposer.newDisposable("JavaRush mentor run input");
            Disposer.register(view, scope);
            this.listening = scope;
            observable.addChangeListener(new ChangeListener() {
               public void textAdded(@NotNull String text, @NotNull ConsoleViewContentType type) {
                  MentorLiveRun.this.heard = true;
                  if (type == ConsoleViewContentType.USER_INPUT && !MentorLiveRun.this.sending) {
                     MentorLiveRun.this.typed(view, text);
                  }
               }
            }, scope);
            if (this.isFinished()) {
               this.stopListening();
            }
         }
      }
   }

   private void stopListening() {
      Disposable scope = this.listening;
      this.listening = null;
      if (scope != null) {
         Disposer.dispose(scope);
      }
   }

   private void typed(ConsoleView view, String text) {
      try {
         int newlines = ConsoleInput.newlines(text);
         if (newlines <= 0) {
            return;
         }

         ConsoleViewImpl impl = this.consoleImpl(view);
         Editor editor = impl == null ? null : impl.getEditor();
         if (editor == null) {
            return;
         }

         List<String> lines = new ArrayList<>(ConsoleInput.linesEntered(editor.getDocument().getCharsSequence(), newlines));
         if (!lines.isEmpty()) {
            lines.set(0, ConsoleInput.typed(lines.get(0), this.prompt()));
         }

         this.entered(lines, "student", true);
      } catch (RuntimeException e) {
         rethrowCancel(e);
         log("Mentor run input is not recorded: " + e);
      }
   }

   private ConsoleView consoleView() {
      RunContentDescriptor descriptor = this.hint != null && this.hint.getProcessHandler() == this.handler ? this.hint : null;
      if (descriptor == null && !this.project.isDisposed()) {
         for (RunContentDescriptor each : RunContentManager.getInstance(this.project).getAllDescriptors()) {
            if (each.getProcessHandler() == this.handler) {
               descriptor = each;
               break;
            }
         }
      }

      return descriptor != null && descriptor.getExecutionConsole() instanceof ConsoleView view ? view : null;
   }

   private ConsoleViewImpl consoleImpl(ConsoleView view) {
      if (view != null && !(view instanceof LanguageConsoleView)) {
         if (view instanceof ConsoleViewImpl impl) {
            return impl;
         } else {
            if (!isBuildView(view.getClass())) {
               return null;
            }

            JComponent root = view.getComponent();
            List<ConsoleViewImpl> found = new ArrayList<>();

            for (Editor editor : EditorFactory.getInstance().getAllEditors()) {
               if (editor.getEditorKind() == EditorKind.CONSOLE && !editor.isDisposed() && SwingUtilities.isDescendingFrom(editor.getComponent(), root)) {
                  ConsoleViewImpl impl = (ConsoleViewImpl)editor.getUserData(ConsoleViewImpl.CONSOLE_VIEW_IN_EDITOR_VIEW);
                  if (impl != null) {
                     found.add(impl);
                  }
               }
            }

            if (found.size() <= 1) {
               return found.isEmpty() ? null : found.get(0);
            }

            String tail = ConsoleInput.tailForMatch(RunRecord.consoleText(this.console.snapshot()));

            for (ConsoleViewImpl impl : found) {
               if (!tail.isEmpty() && impl.getEditor() != null && impl.getEditor().getDocument().getText().stripTrailing().endsWith(tail)) {
                  return impl;
               }
            }

            for (ConsoleViewImpl impl : found) {
               if (impl.getEditor() != null && impl.getEditor().getComponent().isShowing()) {
                  return impl;
               }
            }

            return found.get(0);
         }
      } else {
         return null;
      }
   }

   static boolean isBuildView(Class<?> type) {
      return hierarchy(type).contains("com.intellij.build.BuildView");
   }

   static List<String> hierarchy(Class<?> type) {
      List<String> names = new ArrayList<>();

      for (Class<?> c = type; c != null; c = c.getSuperclass()) {
         names.add(c.getName());
      }

      return names;
   }

   private void later(Runnable task) {
      ApplicationManager.getApplication().invokeLater(() -> {
         try {
            task.run();
         } catch (RuntimeException e) {
            rethrowCancel(e);
            log("Mentor run console is not watched: " + e);
         }
      }, ModalityState.any(), PluginUnload.or(this.project.getDisposed()));
   }

   private static void rethrowCancel(RuntimeException e) {
      if (e instanceof ProcessCanceledException cancelled) {
         throw cancelled;
      }
   }

   private static void log(String message) {
      try {
         ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger().log(Level.INFO, message);
      } catch (RuntimeException | LinkageError var2) {
      }
   }
}
