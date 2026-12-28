package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.service.shared.SharedFiles;
import com.homework.plugin.task.CommandProcessTree;
import com.homework.plugin.task.CourseCommand;
import com.homework.plugin.task.CourseCommands;
import com.homework.plugin.task.CourseTools;
import com.homework.plugin.task.NodeErrorLinks;
import com.homework.plugin.task.OneRunPerTask;
import com.homework.plugin.task.PhpErrorLinks;
import com.homework.plugin.task.PhpServe;
import com.homework.plugin.task.PortProbe;
import com.homework.plugin.task.ProjectInterpreter;
import com.homework.plugin.task.ToolLookup;
import com.homework.plugin.task.ToolPath;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.ProjectKeys;
import com.homework.plugin.util.VfsLookup;
import com.intellij.execution.ExecutionException;
import com.intellij.execution.KillableProcess;
import com.intellij.execution.configurations.GeneralCommandLine;
import com.intellij.execution.configurations.PtyCommandLine;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.execution.filters.TextConsoleBuilder;
import com.intellij.execution.filters.TextConsoleBuilderFactory;
import com.intellij.execution.process.CapturingProcessHandler;
import com.intellij.execution.process.KillableColoredProcessHandler;
import com.intellij.execution.process.KillableProcessHandler;
import com.intellij.execution.process.ProcessEvent;
import com.intellij.execution.process.ProcessHandler;
import com.intellij.execution.process.ProcessListener;
import com.intellij.execution.process.ProcessOutput;
import com.intellij.execution.process.ProcessOutputTypes;
import com.intellij.execution.ui.ConsoleView;
import com.intellij.execution.ui.ConsoleViewContentType;
import com.intellij.execution.ui.RunContentDescriptor;
import com.intellij.execution.ui.RunContentManager;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.WriteIntentReadAction;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.roots.ProjectRootManager;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.util.SystemInfo;
import com.intellij.openapi.util.UserDataHolder;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.terminal.TerminalExecutionConsole;
import com.intellij.util.ConcurrencyUtil;
import com.intellij.util.concurrency.AppExecutorUtil;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

public final class CourseCommandRunner {
   private static final Key<OneRunPerTask.Tabs<RunContentDescriptor>> TABS = ProjectKeys.create("com.homework.plugin.courseCommandTabs");
   private static final Key<OneRunPerTask.Starts> STARTS = ProjectKeys.create("com.homework.plugin.courseCommandStarts");
   private static final Key<Boolean> RESTARTING = Key.create("com.homework.plugin.courseCommandRestarting");
   private static final Key<String> PHP_SERVE = Key.create("com.homework.plugin.phpServe");

   private CourseCommandRunner() {
   }

   public static void run(Project project, CourseCommand command) {
      if (project != null && !project.isDisposed()) {
         String key = OneRunPerTask.key(command.title(), command.workDir());
         RunContentDescriptor previous = tabs(project).get(key);
         ProcessHandler running = previous == null ? null : previous.getProcessHandler();
         switch (OneRunPerTask.decide(
            running != null && !running.isProcessTerminated(), running != null && running.getUserData(RESTARTING) != null, starts(project).busy(key)
         )) {
            case ASK:
               int answer = Messages.showYesNoDialog(
                  project,
                  String.format(text("command.running"), HtmlSafeText.escape(command.title())),
                  command.title(),
                  text("command.restart"),
                  text("button.cancel"),
                  Messages.getQuestionIcon()
               );
               if (answer == 0) {
                  stopThenStart(project, command, previous, running);
               }
               break;
            case START:
               if (PhpServe.isServeCommand(command.steps()) && PortProbe.busy(8000)) {
                  freePortThenStart(project, command, previous);
               } else {
                  startInTab(project, command, previous);
               }
            case IGNORE:
         }
      }
   }

   private static void freePortThenStart(Project project, CourseCommand command, RunContentDescriptor previous) {
      ProcessHandler other = runningServe(project);
      if (other == null) {
         PluginNotifications.warn(HtmlSafeText.escape(command.title()), text("command.port.busy"));
      } else {
         String otherTitle = String.valueOf(other.getUserData(PHP_SERVE));
         int answer = Messages.showYesNoDialog(
            project,
            String.format(text("command.port.other"), HtmlSafeText.escape(otherTitle)),
            command.title(),
            text("command.port.stop"),
            text("button.cancel"),
            Messages.getQuestionIcon()
         );
         if (answer == 0) {
            OneRunPerTask.Restart once = new OneRunPerTask.Restart();
            final Runnable start = () -> {
               if (once.claim()) {
                  ApplicationManager.getApplication().invokeLater(() -> startInTab(project, command, previous), PluginUnload.or(project.getDisposed()));
               }
            };
            other.addProcessListener(new ProcessListener() {
               public void processTerminated(ProcessEvent event) {
                  start.run();
               }
            });
            stopGently(other);
            if (other.isProcessTerminated()) {
               start.run();
            }
         }
      }
   }

   private static ProcessHandler runningServe(Project project) {
      for (RunContentDescriptor descriptor : RunContentManager.getInstance(project).getAllDescriptors()) {
         ProcessHandler handler = descriptor.getProcessHandler();
         if (handler != null && !handler.isProcessTerminated() && handler.getUserData(PHP_SERVE) != null) {
            return handler;
         }
      }

      return null;
   }

   private static void watchServe(CourseCommand command, ProcessHandler handler) {
      if (PhpServe.isServeCommand(command.steps())) {
         handler.putUserData(PHP_SERVE, command.title());
         final AtomicBoolean opened = new AtomicBoolean();
         handler.addProcessListener(new ProcessListener() {
            public void onTextAvailable(ProcessEvent event, Key outputType) {
               if (PhpServe.started(event.getText()) && opened.compareAndSet(false, true)) {
                  BrowserUtil.browse("http://localhost:8000/");
               }
            }
         });
      }
   }

   private static ConsoleView consoleFor(Project project, CourseCommand command) {
      TextConsoleBuilder builder = TextConsoleBuilderFactory.getInstance().createBuilder(project);
      if (PhpErrorLinks.isPhp(command.steps())) {
         builder.addFilter(new PhpOutputFilter(project));
      } else if (NodeErrorLinks.isNode(command.steps())) {
         builder.addFilter(new NodeOutputFilter(project, Path.of(command.workDir())));
      }

      return builder.getConsole();
   }

   private static void startInTab(Project project, CourseCommand command, RunContentDescriptor reuse) {
      starts(project).launch(OneRunPerTask.key(command.title(), command.workDir()), done -> {
         ApplicationManager.getApplication().runWriteAction(() -> FileDocumentManager.getInstance().saveAllDocuments());
         ApplicationManager.getApplication().executeOnPooledThread(() -> {
            CourseCommandRunner.Started started = start(command);
            ApplicationManager.getApplication().invokeLater(() -> {
               try {
                  show(project, command, started, reuse);
               } finally {
                  done.run();
               }
            }, PluginUnload.EXPIRED);
         });
      });
   }

   private static void stopThenStart(Project project, CourseCommand command, RunContentDescriptor previous, ProcessHandler running) {
      String key = OneRunPerTask.key(command.title(), command.workDir());
      OneRunPerTask.Restart restart = new OneRunPerTask.Restart();
      final Runnable again = () -> {
         if (restart.claim()) {
            ApplicationManager.getApplication().invokeLater(() -> {
               if (tabs(project).isCurrent(key, previous)) {
                  startInTab(project, command, previous);
               }
            }, PluginUnload.or(project.getDisposed()));
         }
      };
      running.addProcessListener(new ProcessListener() {
         public void processTerminated(ProcessEvent event) {
            again.run();
         }
      });
      running.putUserData(RESTARTING, Boolean.TRUE);
      stopGently(running);
      if (running.isProcessTerminated()) {
         again.run();
      }
   }

   private static void stopGently(ProcessHandler running) {
      ApplicationManager.getApplication().executeOnPooledThread(running::destroyProcess);
      AppExecutorUtil.getAppScheduledExecutorService().schedule(() -> {
         if (!running.isProcessTerminated() && running instanceof KillableProcess killable && killable.canKillProcess()) {
            killable.killProcess();
         }
      }, 10000L, TimeUnit.MILLISECONDS);
   }

   static OneRunPerTask.Tabs<RunContentDescriptor> tabs(UserDataHolder project) {
      return (OneRunPerTask.Tabs<RunContentDescriptor>)ConcurrencyUtil.computeIfAbsent(project, TABS, OneRunPerTask.Tabs::new);
   }

   static OneRunPerTask.Starts starts(UserDataHolder project) {
      return (OneRunPerTask.Starts)ConcurrencyUtil.computeIfAbsent(project, STARTS, OneRunPerTask.Starts::new);
   }

   public static void runPipInstall(Project project, String folder, String requirements) {
      if (project != null && !project.isDisposed()) {
         ApplicationManager.getApplication().executeOnPooledThread(() -> {
            String python = projectInterpreter(project);
            ApplicationManager.getApplication().invokeLater(() -> {
               if (python == null) {
                  PluginNotifications.warn(text("command.interpreter.missing.title"), text("command.interpreter.missing"));
               } else {
                  run(project, CourseCommands.pipInstall(folder, requirements, python));
               }
            }, PluginUnload.or(project.getDisposed()));
         });
      }
   }

   private static String projectInterpreter(Project project) {
      try {
         Sdk sdk = (Sdk)ApplicationManager.getApplication().runReadAction(() -> ProjectRootManager.getInstance(project).getProjectSdk());
         ToolLookup.Os os = os();
         return ProjectInterpreter.choose(
            sdk == null ? null : sdk.getSdkType().getName(), sdk == null ? null : sdk.getHomePath(), project.getBasePath(), os, path -> isExecutable(path, os)
         );
      } catch (RuntimeException failure) {
         log().log(Level.INFO, "Project interpreter was not read", failure);
         return null;
      }
   }

   private static CourseCommandRunner.Started start(CourseCommand command) {
      String first = command.steps().get(0).get(0);
      List<String> missing = new ArrayList<>();

      try {
         Map<String, String> environment = new GeneralCommandLine().getEffectiveEnvironment();
         ToolLookup.Machine machine = machine(environment);
         List<GeneralCommandLine> lines = new ArrayList<>();

         for (List<String> step : command.steps()) {
            lines.add(commandLine(command, step, machine, environment, missing));
         }

         ProcessHandler handler;
         if (lines.size() == 1) {
            handler = handlerFor(lines.get(0), command.interactive());
         } else {
            CourseCommandRunner.StepsProcessHandler.Texts texts = stepTexts(command.title());
            handler = new CourseCommandRunner.StepsProcessHandler(
               handlerFor(lines.get(0), command.interactive()),
               lines.subList(1, lines.size()),
               line -> handlerFor(line, command.interactive()),
               texts,
               command.quietSteps(),
               command.quietFailed()
            );
         }

         watchServe(command, handler);
         return new CourseCommandRunner.Started(handler, lines.get(command.quietSteps()).getCommandLineString(), null, null, missing);
      } catch (ExecutionException | RuntimeException | LinkageError failure) {
         log().log(Level.INFO, "Course command did not start: " + command.title(), failure);
         return new CourseCommandRunner.Started(null, null, first, failure.getMessage(), missing);
      }
   }

   private static GeneralCommandLine commandLine(
      CourseCommand command, List<String> step, ToolLookup.Machine machine, Map<String, String> environment, List<String> missing
   ) {
      String program = ToolLookup.find(step.get(0), machine, command.workDir());
      List<String> argv = new ArrayList<>(step);
      GeneralCommandLine line = (GeneralCommandLine)(command.interactive() ? new PtyCommandLine() : new GeneralCommandLine());
      if (program != null) {
         argv.set(0, program);
         String node = ToolLookup.find("node", machine, command.workDir());
         ToolPath.Variable path = ToolPath.prepend(environment, ToolPath.folders(program, node, machine.os()), machine.os());
         line.withEnvironment(path.name(), path.value());
      } else {
         if (CourseTools.tellsMissingTool(step.get(0), name -> ToolLookup.find(name, machine, command.workDir()) != null)) {
            missing.add(step.get(0));
         }

         argv.set(0, ToolLookup.fallbackName(step.get(0), machine.os()));
      }

      line.withExePath(argv.get(0));
      line.addParameters(argv.subList(1, argv.size()));
      line.withWorkingDirectory(Path.of(command.workDir()));
      line.withEnvironment(command.env());
      line.withRedirectErrorStream(CourseCommands.mergesErrors(step.get(0)));
      if (command.charset() != null) {
         line.withCharset(command.charset());
      }

      return line;
   }

   private static ProcessHandler handlerFor(GeneralCommandLine line, boolean interactive) throws ExecutionException {
      return (ProcessHandler)(interactive ? new CourseCommandRunner.TreeKillingTerminalHandler(line) : new CourseCommandRunner.TreeKillingHandler(line));
   }

   static <P> ProcessListener softStopTree(final CommandProcessTree<P> tree, final P root) {
      return new ProcessListener() {
         public void processWillTerminate(ProcessEvent event, boolean willBeDestroyed) {
            if (willBeDestroyed) {
               tree.rememberBeforeSoftStop(root);
            }
         }

         public void processTerminated(ProcessEvent event) {
            tree.kill(tree.survivors());
         }
      };
   }

   private static CourseCommandRunner.StepsProcessHandler.Texts stepTexts(final String title) {
      final String runFormat = text("command.header.run");
      final String failedFormat = text("command.failed");
      return new CourseCommandRunner.StepsProcessHandler.Texts() {
         @Override
         public String started(GeneralCommandLine line) {
            return "\n" + String.format(runFormat, line.getCommandLineString()) + "\n";
         }

         @Override
         public String failed(GeneralCommandLine line, Throwable failure) {
            CourseCommandRunner.log().log(Level.INFO, "Course command step did not start: " + title, failure);
            return String.format(failedFormat, line.getExePath()) + "\n" + (failure.getMessage() == null ? "" : failure.getMessage() + "\n");
         }
      };
   }

   private static void show(Project project, CourseCommand command, CourseCommandRunner.Started started, RunContentDescriptor reuse) {
      if (project.isDisposed()) {
         stopOrphan(started.handler());
      } else {
         WriteIntentReadAction.run(
            () -> {
               try {
                  ConsoleView console = (ConsoleView)(command.interactive() && started.handler() != null
                     ? new TerminalExecutionConsole(project, null)
                     : consoleFor(project, command));
                  ProcessHandler handler = started.handler();
                  if (handler != null) {
                     console.attachToProcess(handler);
                  }

                  RunContentDescriptor descriptor = new RunContentDescriptor(console, handler, console.getComponent(), command.title());
                  RunContentManager.getInstance(project).showRunContent(DefaultRunExecutor.getRunExecutorInstance(), descriptor, reuse);
                  Disposer.register(descriptor, tabs(project).remember(OneRunPerTask.key(command.title(), command.workDir()), descriptor)::run);

                  for (String line : command.headerFor(handler != null, started.failedProgram(), started.missing())) {
                     console.print(line + "\n", ConsoleViewContentType.SYSTEM_OUTPUT);
                  }

                  CourseToolsNotice.get().afterRun(project, started.missing());
                  if (handler == null) {
                     console.print(
                        String.format(text("command.failed"), started.failedProgram()) + "\n" + (started.failure() == null ? "" : started.failure() + "\n"),
                        ConsoleViewContentType.ERROR_OUTPUT
                     );
                     MentorRunWatch.refusedCommand(
                        project,
                        command,
                        "tool_missing",
                        null,
                        String.format(text("command.failed"), started.failedProgram()) + (started.failure() == null ? "" : "\n" + started.failure())
                     );
                     return;
                  }

                  console.print(String.format(text("command.header.run"), started.commandLine()) + "\n", ConsoleViewContentType.SYSTEM_OUTPUT);
                  console.print(String.format(text("command.header.folder"), command.workDir()) + "\n\n", ConsoleViewContentType.SYSTEM_OUTPUT);
                  final String exit = text("command.exit");
                  final String vcRuntime = text("command.vcruntime.missing");
                  final boolean php = PhpErrorLinks.isPhp(command.steps());
                  handler.addProcessListener(new ProcessListener() {
                     public void processTerminated(ProcessEvent event) {
                        event.getProcessHandler().notifyTextAvailable("\n" + String.format(exit, event.getExitCode()) + "\n", ProcessOutputTypes.SYSTEM);
                        if (php && PhpErrorLinks.vcRuntimeMissing(event.getExitCode(), SystemInfo.isWindows)) {
                           event.getProcessHandler().notifyTextAvailable(vcRuntime + "\n", ProcessOutputTypes.SYSTEM);
                        }

                        CourseCommandRunner.refresh(command.workDir());
                     }
                  });
                  MentorRunWatch.attachCommand(project, handler, command, descriptor);
                  handler.startNotify();
               } catch (Exception failure) {
                  stopOrphan(started.handler());
                  Failures.logUnlessCancelled(log(), "Course command tab was not shown: " + command.title(), failure);
               }
            }
         );
      }
   }

   private static void stopOrphan(ProcessHandler handler) {
      if (handler != null && !handler.isStartNotified()) {
         handler.startNotify();
         stopGently(handler);
      }
   }

   private static void refresh(String folder) {
      try {
         VirtualFile dir = VfsLookup.refreshAndFind(Path.of(folder));
         if (dir != null) {
            VfsUtil.markDirtyAndRefresh(true, true, true, new VirtualFile[]{dir});
         }
      } catch (RuntimeException failure) {
         log().log(Level.INFO, "Course command folder was not refreshed: " + folder, failure);
      }
   }

   public static ToolLookup.Os os() {
      return SystemInfo.isWindows ? ToolLookup.Os.WINDOWS : (SystemInfo.isMac ? ToolLookup.Os.MAC : ToolLookup.Os.LINUX);
   }

   public static String toolVersion(String tool, String workDir) {
      if (tool == null) {
         return null;
      }

      try {
         ToolLookup.Machine machine = machine(new GeneralCommandLine().getEffectiveEnvironment());
         String program = ToolLookup.find(tool, machine, workDir);
         if (program == null) {
            return null;
         }

         GeneralCommandLine line = new GeneralCommandLine(new String[]{program, "--version"}).withCharset(StandardCharsets.UTF_8);
         if (workDir != null) {
            line.withWorkingDirectory(Path.of(workDir));
         }

         ProcessOutput output = new CapturingProcessHandler(line).runProcess(5000);
         return !output.isTimeout() && output.getExitCode() == 0 ? output.getStdout().trim() : null;
      } catch (ExecutionException | RuntimeException failure) {
         log().log(Level.INFO, "Tool version unknown: " + tool, failure);
         return null;
      }
   }

   static ToolLookup.Machine lookupMachine(Map<String, String> environment) {
      return machine(environment);
   }

   private static ToolLookup.Machine machine(Map<String, String> environment) {
      ToolLookup.Os os = os();
      return new ToolLookup.Machine(
         os,
         environment::get,
         System.getProperty("user.home"),
         SharedFiles.directoryName(),
         os == ToolLookup.Os.WINDOWS ? WindowsUserPath.read() : null,
         path -> isExecutable(path, os),
         CourseCommandRunner::subfolders
      );
   }

   static boolean isExecutable(String path, ToolLookup.Os os) {
      try {
         Path file = Path.of(path);
         return Files.isRegularFile(file) && (os == ToolLookup.Os.WINDOWS || Files.isExecutable(file));
      } catch (InvalidPathException failure) {
         return false;
      }
   }

   private static List<String> subfolders(String folder) {
      try (Stream<Path> children = Files.list(Path.of(folder))) {
         return children.filter(x$0 -> Files.isDirectory(x$0)).map(child -> child.getFileName().toString()).toList();
      } catch (IOException | InvalidPathException failure) {
         return List.of();
      }
   }

   private static String text(String key) {
      return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString(key);
   }

   private static Logger log() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }

   private record Started(ProcessHandler handler, String commandLine, String failedProgram, String failure, List<String> missing) {
   }

   static final class StepsProcessHandler extends ProcessHandler implements KillableProcess {
      private final ProcessHandler first;
      private final List<GeneralCommandLine> rest;
      private final CourseCommandRunner.StepsProcessHandler.Starter starter;
      private final CourseCommandRunner.StepsProcessHandler.Texts texts;
      private final int quiet;
      private final String quietFailed;
      private final Object lock = new Object();
      private ProcessHandler current;
      private int next;
      private boolean stopped;
      private boolean killed;
      private final Object inputLock = new Object();
      private final ByteArrayOutputStream pending = new ByteArrayOutputStream();
      private boolean handedOver;
      private boolean closeOnHandOver;
      private OutputStream sink;
      private final OutputStream input = new OutputStream() {
         @Override
         public void write(int b) throws IOException {
            this.write(new byte[]{(byte)b}, 0, 1);
         }

         @Override
         public void write(byte[] bytes, int offset, int length) throws IOException {
            OutputStream target;
            synchronized (StepsProcessHandler.this.inputLock) {
               if (!StepsProcessHandler.this.handedOver) {
                  if (!StepsProcessHandler.this.closeOnHandOver) {
                     StepsProcessHandler.this.pending.write(bytes, offset, length);
                  }

                  return;
               }

               target = StepsProcessHandler.this.sink;
            }

            if (target != null) {
               target.write(bytes, offset, length);
            }
         }

         @Override
         public void flush() throws IOException {
            OutputStream target;
            synchronized (StepsProcessHandler.this.inputLock) {
               target = StepsProcessHandler.this.sink;
            }

            if (target != null) {
               target.flush();
            }
         }

         @Override
         public void close() throws IOException {
            OutputStream target;
            synchronized (StepsProcessHandler.this.inputLock) {
               if (!StepsProcessHandler.this.handedOver) {
                  StepsProcessHandler.this.closeOnHandOver = true;
                  return;
               }

               target = StepsProcessHandler.this.sink;
            }

            if (target != null) {
               target.close();
            }
         }
      };

      StepsProcessHandler(
         ProcessHandler first,
         List<GeneralCommandLine> rest,
         CourseCommandRunner.StepsProcessHandler.Starter starter,
         CourseCommandRunner.StepsProcessHandler.Texts texts
      ) {
         this(first, rest, starter, texts, 0, null);
      }

      StepsProcessHandler(
         ProcessHandler first,
         List<GeneralCommandLine> rest,
         CourseCommandRunner.StepsProcessHandler.Starter starter,
         CourseCommandRunner.StepsProcessHandler.Texts texts,
         int quiet,
         String quietFailed
      ) {
         this.first = first;
         this.rest = List.copyOf(rest);
         this.starter = starter;
         this.texts = texts;
         this.quiet = quiet;
         this.quietFailed = quietFailed;
         this.current = first;
      }

      public void startNotify() {
         this.follow(this.first, 0);
         super.startNotify();
         this.first.startNotify();
         if (this.rest.isEmpty()) {
            this.handOver(this.first);
         }
      }

      private void advance(int exit) {
         GeneralCommandLine line;
         boolean last;
         boolean quietEnded;
         boolean shown;
         int index;
         synchronized (this.lock) {
            quietEnded = !this.stopped && exit != 0 && this.next < this.quiet;
            line = !this.stopped && exit == 0 && this.next < this.rest.size() ? this.rest.get(this.next++) : null;
            last = this.next >= this.rest.size();
            shown = this.next > this.quiet;
            index = this.next;
         }

         if (line == null) {
            if (quietEnded && this.quietFailed != null) {
               this.notifyTextAvailable("\n" + this.quietFailed + "\n", ProcessOutputTypes.SYSTEM);
            }

            this.notifyProcessTerminated(exit);
         } else {
            ProcessHandler step;
            try {
               if (shown) {
                  this.notifyTextAvailable(this.texts.started(line), ProcessOutputTypes.SYSTEM);
               }

               step = this.starter.start(line);
            } catch (ExecutionException | RuntimeException | LinkageError var18) {
               Throwable failure = var18;

               try {
                  this.notifyTextAvailable(this.texts.failed(line, failure), ProcessOutputTypes.STDERR);
               } finally {
                  this.notifyProcessTerminated(-1);
               }

               return;
            }

            this.follow(step, index);
            boolean kill;
            boolean destroy;
            synchronized (this.lock) {
               this.current = step;
               destroy = this.stopped;
               kill = this.killed;
            }

            step.startNotify();
            if (kill && step instanceof KillableProcess killable) {
               killable.killProcess();
            } else if (destroy) {
               step.destroyProcess();
            } else if (last) {
               this.handOver(step);
            }
         }
      }

      private void follow(ProcessHandler step, int index) {
         final boolean muteEcho = this.quiet > 0 && index <= this.quiet;
         step.addProcessListener(new ProcessListener() {
            public void onTextAvailable(ProcessEvent event, Key outputType) {
               if (!muteEcho || outputType != ProcessOutputTypes.SYSTEM) {
                  StepsProcessHandler.this.notifyTextAvailable(event.getText(), outputType);
               }
            }

            public void processTerminated(ProcessEvent event) {
               StepsProcessHandler.this.advance(event.getExitCode());
            }
         });
      }

      protected void destroyProcessImpl() {
         ProcessHandler step;
         synchronized (this.lock) {
            this.stopped = true;
            step = this.current;
         }

         step.destroyProcess();
      }

      protected void detachProcessImpl() {
         ProcessHandler step;
         synchronized (this.lock) {
            this.stopped = true;
            step = this.current;
         }

         step.detachProcess();
         this.notifyProcessDetached();
      }

      public boolean detachIsDefault() {
         return false;
      }

      private void handOver(ProcessHandler last) {
         OutputStream target = last.getProcessInput();

         boolean close;
         while (true) {
            byte[] chunk;
            synchronized (this.inputLock) {
               if (target == null || this.pending.size() == 0) {
                  this.sink = target;
                  this.handedOver = true;
                  close = this.closeOnHandOver;
                  this.pending.reset();
                  break;
               }

               chunk = this.pending.toByteArray();
               this.pending.reset();
            }

            try {
               target.write(chunk);
               target.flush();
            } catch (IOException gone) {
               CourseCommandRunner.log().log(Level.INFO, "Course command input not delivered: the program has already ended", gone);
               target = null;
            }
         }

         if (close && target != null) {
            try {
               target.close();
            } catch (IOException gone) {
               CourseCommandRunner.log().log(Level.INFO, "Course command input not closed: the program has already ended", gone);
            }
         }
      }

      public OutputStream getProcessInput() {
         return this.input;
      }

      public boolean canKillProcess() {
         ProcessHandler step;
         synchronized (this.lock) {
            step = this.current;
         }

         return step instanceof KillableProcess killable && killable.canKillProcess();
      }

      public void killProcess() {
         ProcessHandler step;
         synchronized (this.lock) {
            this.stopped = true;
            this.killed = true;
            step = this.current;
         }

         if (step instanceof KillableProcess killable) {
            killable.killProcess();
         }
      }

      interface Starter {
         ProcessHandler start(GeneralCommandLine var1) throws ExecutionException;
      }

      interface Texts {
         String started(GeneralCommandLine var1);

         String failed(GeneralCommandLine var1, Throwable var2);
      }
   }

   static final class TreeKillingHandler extends KillableColoredProcessHandler {
      private final CommandProcessTree<ProcessHandle> tree = CommandProcessTree.system();
      private final ProcessHandle root = CommandProcessTree.handleOf(this.getProcess());

      TreeKillingHandler(GeneralCommandLine line) throws ExecutionException {
         super(line);
         this.addProcessListener(CourseCommandRunner.softStopTree(this.tree, this.root));
      }

      public void killProcess() {
         List<ProcessHandle> victims = this.tree.toKill(this.root);

         try {
            super.killProcess();
         } finally {
            this.tree.kill(victims);
         }
      }
   }

   static final class TreeKillingTerminalHandler extends KillableProcessHandler {
      private final CommandProcessTree<ProcessHandle> tree = CommandProcessTree.system();
      private final ProcessHandle root = CommandProcessTree.handleOf(this.getProcess());

      TreeKillingTerminalHandler(GeneralCommandLine line) throws ExecutionException {
         super(line);
         this.addProcessListener(CourseCommandRunner.softStopTree(this.tree, this.root));
      }

      public void killProcess() {
         List<ProcessHandle> victims = this.tree.toKill(this.root);

         try {
            super.killProcess();
         } finally {
            this.tree.kill(victims);
         }
      }
   }
}
