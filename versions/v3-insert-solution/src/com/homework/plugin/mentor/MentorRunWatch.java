package com.homework.plugin.mentor;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.task.Task;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.ProjectKeys;
import com.intellij.execution.process.ProcessEvent;
import com.intellij.execution.process.ProcessHandler;
import com.intellij.execution.process.ProcessListener;
import com.intellij.execution.process.ProcessOutputType;
import com.intellij.execution.ui.RunContentDescriptor;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.util.UserDataHolder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class MentorRunWatch {
   static final long WINDOW_MS = 180000L;
   private static final Key<MentorRunWatch.Expected> EXPECTED = ProjectKeys.create("com.homework.plugin.mentor.expectedRun");
   private static final Key<MentorRunWatch.Expected> EXPECTED_COMMAND = ProjectKeys.create("com.homework.plugin.mentor.expectedCommand");
   private static final Object LOCK = new Object();
   private static final Map<String, AtomicLong> GENERATIONS = new ConcurrentHashMap<>();
   private static final Map<ProcessHandler, ProcessListener> ATTACHED = new ConcurrentHashMap<>();
   private static final Map<String, MentorLiveRun> LIVE = new ConcurrentHashMap<>();
   private static final Map<ProcessHandler, MentorLiveRun> RUNS = new ConcurrentHashMap<>();

   private MentorRunWatch() {
   }

   public static void expect(Project project, Task task, boolean debug, String startedBy) {
      put(project, EXPECTED, task, debug, null, startedBy);
   }

   public static void expectCommand(Project project, Task task, Object command, String startedBy) {
      put(project, EXPECTED_COMMAND, task, false, command, startedBy);
   }

   private static void put(Project project, Key<MentorRunWatch.Expected> key, Task task, boolean debug, Object command, String startedBy) {
      if (project != null && task != null && task.getKey() != null) {
         synchronized (LOCK) {
            project.putUserData(key, new MentorRunWatch.Expected(task.getKey(), debug ? "Debug" : "Run", System.currentTimeMillis(), command, startedBy));
         }
      }
   }

   static MentorRunWatch.Expected take(UserDataHolder project, Key<MentorRunWatch.Expected> key, Object command, long now) {
      if (project == null) {
         return null;
      }

      synchronized (LOCK) {
         MentorRunWatch.Expected expected = (MentorRunWatch.Expected)project.getUserData(key);
         if (expected != null && (command == null || expected.command() == command)) {
            project.putUserData(key, null);
            return fresh(expected, now) ? expected : null;
         } else {
            return null;
         }
      }
   }

   static boolean fresh(MentorRunWatch.Expected expected, long now) {
      return expected != null && now - expected.at() >= 0L && now - expected.at() <= 180000L;
   }

   static Boolean stream(Key<?> outputType) {
      if (ProcessOutputType.isStdout(outputType)) {
         return Boolean.TRUE;
      } else {
         return ProcessOutputType.isStderr(outputType) ? Boolean.FALSE : null;
      }
   }

   static long nextGeneration(String taskKey) {
      return GENERATIONS.computeIfAbsent(taskKey, k -> new AtomicLong()).incrementAndGet();
   }

   static boolean isLatest(String taskKey, long generation) {
      AtomicLong current = GENERATIONS.get(taskKey);
      return current != null && current.get() == generation;
   }

   public static void attach(Project project, ProcessHandler handler, String executor, RunContentDescriptor descriptor) {
      attach(project, handler, executor, EXPECTED, null, descriptor);
   }

   public static void attachCommand(Project project, ProcessHandler handler, Object command, RunContentDescriptor descriptor) {
      attach(project, handler, "Run", EXPECTED_COMMAND, command, descriptor);
   }

   static MentorLiveRun live(String taskKey) {
      MentorLiveRun run = taskKey == null ? null : LIVE.get(taskKey);
      return run != null && !run.handler().isProcessTerminated() ? run : null;
   }

   private static void attach(
      Project project, ProcessHandler handler, String executor, Key<MentorRunWatch.Expected> key, Object command, RunContentDescriptor descriptor
   ) {
      try {
         if (handler == null) {
            return;
         }

         MentorRunWatch.Expected expected = take(project, key, command, System.currentTimeMillis());
         if (expected == null) {
            return;
         }

         final String taskKey = expected.taskKey();
         MentorRunFile file = MentorRunFile.of(taskKey, executor, expected.startedBy(), nextGeneration(taskKey), log());
         final MentorLiveRun live = new MentorLiveRun(project, handler, descriptor, file);
         ProcessListener listener = new ProcessListener() {
            public void onTextAvailable(ProcessEvent event, Key outputType) {
               Boolean out = MentorRunWatch.stream(outputType);
               if (out != null) {
                  live.output(event.getText(), out);
               }
            }

            public void processTerminated(ProcessEvent event) {
               live.done(event.getExitCode());
               MentorRunWatch.LIVE.remove(taskKey, live);
               MentorRunWatch.RUNS.remove(event.getProcessHandler(), live);
               MentorRunWatch.detach(event.getProcessHandler(), this);
            }
         };
         LIVE.put(taskKey, live);
         RUNS.put(handler, live);
         ATTACHED.put(handler, listener);
         handler.addProcessListener(listener);
         ApplicationManager.getApplication().executeOnPooledThread(live::started);
         if (handler.isProcessTerminated()) {
            Integer exit = handler.getExitCode();
            live.done(exit == null ? -1 : exit);
            LIVE.remove(taskKey, live);
            RUNS.remove(handler, live);
            detach(handler, listener);
         }
      } catch (RuntimeException | LinkageError e) {
         log().log(Level.INFO, "Mentor run file: the process is not watched", e);
      }
   }

   public static void notStarted(Project project, String executor, Throwable cause) {
      String reason = cause == null ? "before_run_failed" : "start_failed";
      finishWithoutProcess(project, reason, List.of());
   }

   public static void buildFailed(Project project, List<RunRecord.CompileError> errors) {
      finishWithoutProcess(project, "build_failed", errors == null ? List.of() : errors);
   }

   public static void refused(Project project, String reason, String title, String body) {
      finishWithoutProcess(project, EXPECTED, null, reason, List.of(), RunRecord.plainMessage(title, body));
   }

   public static void refusedCommand(Project project, Object command, String reason, String title, String body) {
      finishWithoutProcess(project, EXPECTED_COMMAND, command, reason, List.of(), RunRecord.plainMessage(title, body));
   }

   public static void openedInBrowser(Project project) {
      finishWithoutProcess(project, EXPECTED, null, "opened_in_browser", List.of(), null);
   }

   private static void finishWithoutProcess(Project project, String reason, List<RunRecord.CompileError> errors) {
      finishWithoutProcess(project, EXPECTED, null, reason, errors, null);
   }

   private static void finishWithoutProcess(
      Project project, Key<MentorRunWatch.Expected> key, Object command, String reason, List<RunRecord.CompileError> errors, String message
   ) {
      try {
         MentorRunWatch.Expected expected = take(project, key, command, System.currentTimeMillis());
         if (expected == null) {
            return;
         }

         MentorRunFile file = MentorRunFile.of(expected.taskKey(), expected.executor(), expected.startedBy(), nextGeneration(expected.taskKey()), log());
         List<RunRecord.CompileError> copy = new ArrayList<>(errors);
         ApplicationManager.getApplication().executeOnPooledThread(() -> file.notStarted(reason, copy, message));
      } catch (RuntimeException | LinkageError e) {
         log().log(Level.INFO, "Mentor run file: not-started is not written", e);
      }
   }

   private static void detach(ProcessHandler handler, ProcessListener listener) {
      if (handler != null && ATTACHED.remove(handler, listener)) {
         handler.removeProcessListener(listener);
      }
   }

   static void detachAll() {
      for (Entry<ProcessHandler, ProcessListener> entry : List.copyOf(ATTACHED.entrySet())) {
         detach(entry.getKey(), entry.getValue());
      }

      for (MentorLiveRun run : List.copyOf(RUNS.values())) {
         run.stop();
      }

      RUNS.clear();
      LIVE.clear();
      GENERATIONS.clear();
   }

   private static Logger log() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }

   static {
      PluginUnload.onUnload(MentorRunWatch::detachAll);
   }

   record Expected(String taskKey, String executor, long at, Object command, String startedBy) {
      Expected(String taskKey, long at) {
         this(taskKey, "Run", at, null, "ide");
      }

      Expected(String taskKey, String executor, long at, Object command) {
         this(taskKey, executor, at, command, "ide");
      }
   }
}
