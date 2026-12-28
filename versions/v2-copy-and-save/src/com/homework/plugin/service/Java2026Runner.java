package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.service.lang.GradleProjects;
import com.homework.plugin.service.lang.GradleTaskRunner;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskFolderWalk;
import com.homework.plugin.task.Java2026Gradle;
import com.homework.plugin.task.JavaRunSetup;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PluginUnload;
import com.intellij.execution.Executor;
import com.intellij.execution.ProgramRunnerUtil;
import com.intellij.execution.RunManager;
import com.intellij.execution.RunnerAndConfigurationSettings;
import com.intellij.execution.application.ApplicationConfiguration;
import com.intellij.execution.application.ApplicationConfigurationType;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.execution.runners.ExecutionEnvironmentBuilder;
import com.intellij.ide.actions.RevealFileAction;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.WriteIntentReadAction;
import com.intellij.openapi.compiler.CompileContext;
import com.intellij.openapi.compiler.CompilerManager;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleUtilCore;
import com.intellij.openapi.project.IndexNotReadyException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Computable;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileVisitor;
import com.intellij.openapi.vfs.VirtualFileVisitor.Option;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.util.PsiMethodUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

public final class Java2026Runner {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final AtomicLong clicks = new AtomicLong();

   public void run(Task task, boolean debug) {
      if (task != null && task.getKey() != null) {
         String key = task.getNormalizedKey();
         Project project = this.pluginRegistry.getCurrentProject();
         if (project != null && !project.isDisposed()) {
            TaskFilesService files = taskFiles();
            Path folder = files.getTaskFilesRootPath(task);
            VirtualFile root = underWriteIntent(() -> files.getTaskFilesRootVirtualFile(task));
            String title = task.getTitle() != null ? task.getTitle() : task.getKey();
            String folderPath = root != null ? root.getPath() : folder.toString().replace('\\', '/');
            Java2026Runner.Click click = new Java2026Runner.Click(project, key, title, folder, folderPath, this.clicks.incrementAndGet());
            JavaRunSetup.expiredByClick(click.folderPath()).forEach(PluginNotifications::expire);
            if (root == null) {
               this.log.log(Level.INFO, "Java 2026: the folder of " + key + " is not on disk, nothing to run");
               this.noMain(click);
            } else {
               GradleProjects gradle = GradleProjects.get();
               boolean linked = gradle != null && gradle.isLinked(project, folderPath);
               boolean linking = gradle != null && gradle.isLinking(project, folderPath);

               Java2026Runner.Decision decision;
               try {
                  decision = (Java2026Runner.Decision)ApplicationManager.getApplication()
                     .runReadAction(() -> this.decide(project, key, root, gradle != null, linked, linking, debug));
               } catch (IndexNotReadyException e) {
                  this.indexing(click);
                  return;
               }

               this.log.log(Level.INFO, "Java 2026: " + (debug ? "debug " : "run ") + key + " → " + decision.route());
               switch (decision.route()) {
                  case MAIN_CLASS:
                     this.compileAndRun(click, task, files, debug);
                     break;
                  case IDE_DELEGATED_MAIN:
                     this.runDelegated(click, decision.main(), debug);
                     break;
                  case GRADLE_BOOT_RUN:
                  case GRADLE_RUN:
                     this.runGradleTask(click, JavaRunSetup.gradleTask(decision.route()), debug);
                     break;
                  case GRADLE_BUILD:
                     this.build(click, decision.kind());
                     break;
                  case EXPLAIN_NO_GRADLE:
                     this.noGradle(click);
                     break;
                  case EXPLAIN_NOT_LINKED:
                     this.notLinked(click, decision.script());
                     break;
                  case EXPLAIN_LINKING:
                     this.told(click, "not_linked", false, text("run.gradle.linking.title"), text("run.gradle.linking", click.title()));
                     break;
                  case EXPLAIN_PAPER_DEBUG:
                     this.told(click, "build_only", true, text("run.paper.debug.title"), text("run.paper.debug"));
                     break;
                  case EXPLAIN_LINK_YOURSELF:
                     this.linkYourself(click, decision.script());
                     break;
                  case LEGACY:
                     this.log.log(Level.INFO, "Java 2026: " + key + " is not a Java 2026 task, nothing to run here");
               }
            }
         } else {
            this.log.log(Level.INFO, "Java 2026: " + key + " is not run: no open project");
         }
      }
   }

   private Java2026Runner.Decision decide(Project project, String key, VirtualFile root, boolean gradleSupport, boolean linked, boolean linking, boolean debug) {
      String script = JavaRunSetup.buildScript(
         this.scriptText(root.findChild("build.gradle.kts")),
         this.scriptText(root.findChild("build.gradle")),
         root.findChild("settings.gradle.kts") != null || root.findChild("settings.gradle") != null
      );
      PsiClass[] main = new PsiClass[1];
      JavaRunSetup.Route route = JavaRunSetup.route(key, script, Java2026Gradle.autoLinkEnabled(), gradleSupport, linked, linking, () -> {
         main[0] = findMain(project, this.javaFiles(key, root));
         return main[0] != null && inOwnModule(main[0]);
      }, debug);
      VirtualFile toLink = null;
      if (route == JavaRunSetup.Route.EXPLAIN_NOT_LINKED || route == JavaRunSetup.Route.EXPLAIN_LINK_YOURSELF) {
         List<String> names = new ArrayList<>();

         for (VirtualFile child : root.getChildren()) {
            names.add(child.getName());
         }

         String scriptName = Java2026Gradle.scriptToLink(names);
         toLink = scriptName == null ? null : root.findChild(scriptName);
      }

      return new Java2026Runner.Decision(route, JavaRunSetup.kindOf(script), main[0], toLink);
   }

   private String scriptText(VirtualFile file) {
      if (file != null && !file.isDirectory()) {
         Document document = FileDocumentManager.getInstance().getCachedDocument(file);
         if (document != null) {
            return document.getText();
         }

         try {
            return VfsUtilCore.loadText(file);
         } catch (IOException e) {
            this.log.log(Level.INFO, "Java 2026: " + file.getPath() + " is not readable: " + e);
            return "";
         }
      } else {
         return null;
      }
   }

   private static boolean inOwnModule(PsiClass main) {
      Module module = ModuleUtilCore.findModuleForPsiElement(main);
      return module != null && !module.getName().equals(courseModuleName());
   }

   private List<VirtualFile> javaFiles(final String key, final VirtualFile root) {
      final TaskFilesService files = taskFiles();
      final List<VirtualFile> result = new ArrayList<>();
      VfsUtilCore.visitChildrenRecursively(root, new VirtualFileVisitor<Void>(new Option[0]) {
         public boolean visitFile(VirtualFile file) {
            if (TaskFolderWalk.skips(key, root, file)) {
               return false;
            }

            if (files.isJavaFile(file)) {
               result.add(file);
            }

            return true;
         }
      });
      return result;
   }

   private static PsiClass findMain(Project project, List<VirtualFile> javaFiles) {
      PsiManager psi = PsiManager.getInstance(project);

      for (VirtualFile file : javaFiles) {
         if (file.isValid() && psi.findFile(file) instanceof PsiJavaFile javaFile) {
            for (PsiClass candidate : javaFile.getClasses()) {
               if (PsiMethodUtil.findMainMethod(candidate) != null) {
                  return candidate;
               }
            }
         }
      }

      return null;
   }

   private void compileAndRun(Java2026Runner.Click click, Task task, TaskFilesService files, boolean debug) {
      underWriteIntent(() -> {
         VirtualFile[] javaFiles = files.getJavaFilesForTask(task).toArray(new VirtualFile[0]);
         CompilerManager.getInstance(click.project()).compile(javaFiles, (aborted, errors, warnings, context) -> {
            JavaRunSetup.AfterCompile next = JavaRunSetup.afterCompile(click.key(), aborted, errors);
            if (ApplicationManager.getApplication().isDispatchThread()) {
               this.afterCompile(click, javaFiles, debug, next, context);
            } else {
               ApplicationManager.getApplication().invokeLater(() -> this.afterCompile(click, javaFiles, debug, next, context), PluginUnload.EXPIRED);
            }
         });
         return null;
      });
   }

   private void afterCompile(Java2026Runner.Click click, VirtualFile[] javaFiles, boolean debug, JavaRunSetup.AfterCompile next, CompileContext context) {
      try {
         this.compiled(click, javaFiles, debug, next, context);
      } catch (Exception e) {
         Failures.logUnlessCancelled(this.log, "Java 2026: " + click.key() + " was not run after compilation", e);
      }
   }

   private void compiled(Java2026Runner.Click click, VirtualFile[] javaFiles, boolean debug, JavaRunSetup.AfterCompile next, CompileContext context) {
      Project project = click.project();
      if (!project.isDisposed()) {
         if (next == JavaRunSetup.AfterCompile.EXPLAIN_ERRORS) {
            this.compileErrors(click, javaFiles, context);
         } else if (next != JavaRunSetup.AfterCompile.RUN) {
            this.log.log(Level.INFO, "Java 2026: compilation of " + click.key() + " was aborted, nothing is run");
            this.withoutJdk(click, javaFiles);
         } else {
            JavaRunConfiguration configuration;
            try {
               configuration = (JavaRunConfiguration)ApplicationManager.getApplication().runReadAction(() -> {
                  PsiClass main = findMain(project, List.of(javaFiles));
                  if (main == null) {
                     return null;
                  }

                  JavaRunConfiguration own = new JavaRunConfiguration(click.title(), project);
                  own.setMainClass(main);
                  return configured(own, click, "-Dfile.encoding=UTF-8");
               });
            } catch (IndexNotReadyException e) {
               this.indexing(click);
               return;
            }

            if (configuration == null) {
               if (!this.withoutJdk(click, javaFiles)) {
                  this.noMain(click);
               }
            } else {
               this.execute(click, configuration, debug);
            }
         }
      }
   }

   private void compileErrors(Java2026Runner.Click click, VirtualFile[] javaFiles, CompileContext context) {
      if (!this.withoutJdk(click, javaFiles)) {
         JavaCompileErrors errors = JavaCompileErrors.get();
         if (errors != null) {
            errors.explain(click.project(), click.key(), click.title(), context);
         }
      }
   }

   private boolean withoutJdk(Java2026Runner.Click click, VirtualFile[] javaFiles) {
      JavaRunJdk jdk = JavaRunJdk.get();
      return jdk != null && jdk.explain(click.project(), click.key(), javaFiles);
   }

   private void runDelegated(Java2026Runner.Click click, PsiClass main, boolean debug) {
      RunnerAndConfigurationSettings settings;
      try {
         settings = (RunnerAndConfigurationSettings)ApplicationManager.getApplication()
            .runReadAction(
               () -> {
                  if (main != null && main.isValid()) {
                     RunnerAndConfigurationSettings fromTemplate = RunManager.getInstance(click.project())
                        .createConfiguration(click.title(), ApplicationConfigurationType.getInstance().getConfigurationFactories()[0]);
                     if (fromTemplate.getConfiguration() instanceof ApplicationConfiguration delegated) {
                        delegated.setMainClass(main);
                        configured(delegated, click, "-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8");
                        return fromTemplate;
                     } else {
                        return null;
                     }
                  } else {
                     return null;
                  }
               }
            );
      } catch (IndexNotReadyException e) {
         this.indexing(click);
         return;
      }

      if (settings == null) {
         this.noMain(click);
      } else {
         this.executeDelegated(click, settings, debug);
      }
   }

   private static <C extends ApplicationConfiguration> C configured(C configuration, Java2026Runner.Click click, String vmParameters) {
      configuration.setVMParameters(vmParameters);
      if (JavaRunSetup.useTaskFolderAsWorkingDir(click.key())) {
         configuration.setWorkingDirectory(click.folder().toString());
      }

      return configuration;
   }

   private void execute(Java2026Runner.Click click, JavaRunConfiguration configuration, boolean debug) {
      Executor executor = debug ? DefaultDebugExecutor.getDebugExecutorInstance() : DefaultRunExecutor.getRunExecutorInstance();
      underWriteIntent(() -> {
         try {
            ExecutionEnvironmentBuilder.create(executor, configuration).buildAndExecute();
         } catch (Exception e) {
            this.notStarted(click, e);
         }

         return null;
      });
   }

   private void executeDelegated(Java2026Runner.Click click, RunnerAndConfigurationSettings settings, boolean debug) {
      Executor executor = debug ? DefaultDebugExecutor.getDebugExecutorInstance() : DefaultRunExecutor.getRunExecutorInstance();
      underWriteIntent(() -> {
         try {
            ProgramRunnerUtil.executeConfiguration(settings, executor);
         } catch (Exception e) {
            this.notStarted(click, e);
         }

         return null;
      });
   }

   private void notStarted(Java2026Runner.Click click, Exception failure) {
      Failures.logUnlessCancelled(this.log, "Java 2026: " + click.key() + " was not started", failure);
      PluginNotifications.warnOnce("run.result", text("run.not.started.title"), text("run.not.started", click.title()));
      MentorRunWatch.refused(click.project(), "start_failed", null, null);
   }

   private void runGradleTask(Java2026Runner.Click click, String gradleTask, boolean debug) {
      GradleTaskRunner runner = GradleTaskRunner.get();
      if (runner == null
         || !underWriteIntent(
            () -> runner.runConfiguration(click.project(), click.folderPath(), gradleTask, JavaRunSetup.configurationName(click.title(), gradleTask), debug)
         )) {
         this.noGradle(click);
      }
   }

   private void build(Java2026Runner.Click click, JavaRunSetup.GradleKind kind) {
      GradleTaskRunner runner = GradleTaskRunner.get();
      if (runner == null
         || !underWriteIntent(() -> runner.build(click.project(), click.folderPath(), click.title(), success -> this.built(click, kind, success)))) {
         this.noGradle(click);
      }
   }

   private void built(Java2026Runner.Click click, JavaRunSetup.GradleKind kind, boolean success) {
      if (!click.project().isDisposed()) {
         String balloon = JavaRunSetup.outcomeBalloon(this.clicks.get() != click.number(), click.folderPath());
         if (!success) {
            PluginNotifications.warnOnce(balloon, text("run.build.failed.title"), text("run.build.failed", click.title()));
            this.mentorBuilt(click, text("run.build.failed.title"), text("run.build.failed", click.title()));
            this.log.log(Level.INFO, "Java 2026: Gradle build of " + click.key() + " failed");
         } else if (kind != JavaRunSetup.GradleKind.PAPER) {
            PluginNotifications.offerOnce(balloon, text("run.plain.built.title"), text("run.plain.built", click.title()), null, null);
            this.mentorBuilt(click, text("run.plain.built.title"), text("run.plain.built", click.title()));
         } else {
            Path libs = click.folder().resolve("build").resolve("libs");
            String jar = JavaRunSetup.builtJar(this.jars(libs));
            if (jar == null) {
               PluginNotifications.offerOnce(balloon, text("run.paper.built.title"), text("run.build.no.jar", click.title()), null, null);
               this.mentorBuilt(click, text("run.paper.built.title"), text("run.build.no.jar", click.title()));
            } else {
               Path jarPath = libs.resolve(jar);
               String shown = text("run.paper.built", "build/libs/" + jar);
               this.mentorBuilt(click, text("run.paper.built.title"), shown);
               if (RevealFileAction.isSupported()) {
                  PluginNotifications.offerOnce(balloon, text("run.paper.built.title"), shown, text("run.reveal.jar"), () -> RevealFileAction.openFile(jarPath));
               } else {
                  PluginNotifications.offerOnce(balloon, text("run.paper.built.title"), shown, null, null);
               }
            }
         }
      }
   }

   private List<JavaRunSetup.JarFile> jars(Path libs) {
      List<JavaRunSetup.JarFile> found = new ArrayList<>();

      try (Stream<Path> children = Files.list(libs)) {
         for (Path child : children::iterator) {
            if (Files.isRegularFile(child)) {
               found.add(new JavaRunSetup.JarFile(String.valueOf(child.getFileName()), Files.getLastModifiedTime(child).toMillis()));
            }
         }
      } catch (IOException e) {
         this.log.log(Level.INFO, "Java 2026: " + libs + " is not readable: " + e);
      }

      return found;
   }

   private void notLinked(Java2026Runner.Click click, VirtualFile script) {
      String title = text("run.gradle.not.linked.title");
      String body = text("run.gradle.not.linked", click.title());
      MentorRunWatch.refused(click.project(), "not_linked", title, body);
      if (script == null) {
         PluginNotifications.offerOnce("run.result", title, body, null, null);
      } else {
         PluginNotifications.offerOnce("run.result", title, body, text("file.gradle.link"), () -> {
            GradleProjects gradle = GradleProjects.get();
            if (gradle != null && !click.project().isDisposed() && script.isValid()) {
               gradle.link(click.project(), script, true);
            }
         });
      }
   }

   private void linkYourself(Java2026Runner.Click click, VirtualFile script) {
      String name = JavaRunSetup.linkHintScript(script == null ? List.of() : List.of(script.getName()));
      this.told(
         click,
         "not_linked",
         false,
         text("run.gradle.not.linked.title"),
         String.format(text("run.gradle.link.yourself"), HtmlSafeText.escape(click.title()), HtmlSafeText.escape(name))
      );
   }

   private void noGradle(Java2026Runner.Click click) {
      this.told(click, "not_linked", true, text("run.gradle.unavailable.title"), text("run.gradle.unavailable", click.title()));
   }

   private void noMain(Java2026Runner.Click click) {
      this.told(click, "no_entry", true, text("run.failed.title"), text("run.failed.pattern", click.title()));
   }

   private void told(Java2026Runner.Click click, String reason, boolean warning, String title, String body) {
      if (warning) {
         PluginNotifications.warnOnce("run.result", title, body);
      } else {
         PluginNotifications.offerOnce("run.result", title, body, null, null);
      }

      MentorRunWatch.refused(click.project(), reason, title, body);
   }

   private void mentorBuilt(Java2026Runner.Click click, String title, String body) {
      MentorRunWatch.refused(click.project(), "build_only", title, body);
   }

   private void indexing(Java2026Runner.Click click) {
      this.log.log(Level.INFO, "Java 2026: " + click.key() + " is not run: the IDE is indexing");
      PluginNotifications.offerOnce("run.result", text("run.indexing.title"), text("run.indexing"), null, null);
   }

   private static <T> T underWriteIntent(Computable<T> work) {
      return (T)WriteIntentReadAction.compute(work);
   }

   private static String text(String key, String argument) {
      return String.format(texts().getString(key), HtmlSafeText.escape(argument));
   }

   private static String text(String key) {
      return texts().getString(key);
   }

   private static LocalizationService texts() {
      return (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
   }

   private static TaskFilesService taskFiles() {
      return ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class)).getService(TaskFilesService.class);
   }

   private static String courseModuleName() {
      return ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("project.name");
   }

   record Click(Project project, String key, String title, Path folder, String folderPath, long number) {
   }

   record Decision(JavaRunSetup.Route route, JavaRunSetup.GradleKind kind, PsiClass main, VirtualFile script) {
   }
}
