package com.homework.plugin.service;

import com.google.common.collect.Lists;
import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.service.lang.LanguageServiceCast;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.homework.plugin.task.JavaRunSetup;
import com.homework.plugin.task.RunRoute;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.intellij.compiler.options.CompileStepBeforeRun.MakeBeforeRunTask;
import com.intellij.execution.BeforeRunTask;
import com.intellij.execution.ExecutionException;
import com.intellij.execution.Executor;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.execution.runners.ExecutionEnvironmentBuilder;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.compiler.CompileContext;
import com.intellij.openapi.compiler.CompilerManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiClass;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class JavaTaskRunDebugService implements TaskRunDebugService {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);
   private final Logger logger = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   @Override
   public void runTask(Task task) {
      this.logger.log(Level.INFO, "Run started");
      if (!this.pythonCourseInIdea(task)) {
         if (task != null && RunRoute.of(task.getNormalizedKey(), PluginPlatform.INTELLIJ) == RunRoute.Exit.COURSE) {
            Java2026Runner runner = (Java2026Runner)ApplicationManager.getApplication().getService(Java2026Runner.class);
            if (runner != null) {
               runner.run(task, false);
               return;
            }
         }

         PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
         if (settings.getProfessionOrUnknown() == ProfessionInfo.FRONTEND_FULLSTACK) {
            BrowserUtil.browse(this.taskFilesService.getEntryPointFile(task));
            MentorRunWatch.openedInBrowser(this.pluginRegistry.getCurrentProject());
         } else {
            PluginNotifications.expire("run.result");
            VirtualFile[] javaFiles = this.taskFilesService.getJavaFilesForTask(task).toArray(new VirtualFile[0]);
            ApplicationManager.getApplication()
               .runWriteAction(
                  () -> CompilerManager.getInstance(this.pluginRegistry.getCurrentProject())
                     .compile(
                        javaFiles,
                        (aborted, errors, warnings, compileContext) -> {
                           this.logger.log(Level.INFO, "Compilation started");
                           JavaRunSetup.onCompiled(
                              JavaRunSetup.afterCompile(task.getNormalizedKey(), aborted, errors),
                              () -> ApplicationManager.getApplication().runWriteAction(() -> {
                                 JavaRunConfiguration applicationConfiguration = this.getApplicationConfiguration(task, javaFiles);
                                 if (!Objects.isNull(applicationConfiguration)) {
                                    applicationConfiguration.setVMParameters("-Dfile.encoding=UTF-8");
                                    if (settings.getProfessionOrUnknown() == ProfessionInfo.KOTLIN) {
                                       MakeBeforeRunTask beforeRunTask = new MakeBeforeRunTask();
                                       applicationConfiguration.setBeforeRunTasks(Lists.newArrayList(new BeforeRunTask[]{beforeRunTask}));
                                    }

                                    this.logger.log(Level.INFO, "0 errors.");
                                    Executor runExecutor = DefaultRunExecutor.getRunExecutorInstance();
                                    ExecutionEnvironmentBuilder environmentBuilder = ExecutionEnvironmentBuilder.create(runExecutor, applicationConfiguration);
                                    this.logger.log(Level.INFO, "Ready for execute");

                                    try {
                                       environmentBuilder.buildAndExecute();
                                       this.logger.log(Level.INFO, "Executed");
                                    } catch (ExecutionException e) {
                                       this.logger.log(Level.SEVERE, "Error during execution", e);
                                    }
                                 }
                              }),
                              () -> this.explainCompileErrors(task, javaFiles, compileContext)
                           );
                        }
                     )
               );
         }
      }
   }

   @Override
   public void debugTask(Task task) {
      if (!this.pythonCourseInIdea(task)) {
         if (task != null && RunRoute.of(task.getNormalizedKey(), PluginPlatform.INTELLIJ) == RunRoute.Exit.COURSE) {
            Java2026Runner runner = (Java2026Runner)ApplicationManager.getApplication().getService(Java2026Runner.class);
            if (runner != null) {
               runner.run(task, true);
               return;
            }
         }

         PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
         if (settings.getProfessionOrUnknown() != ProfessionInfo.FRONTEND_FULLSTACK) {
            PluginNotifications.expire("run.result");
            ApplicationManager.getApplication()
               .runWriteAction(
                  () -> {
                     VirtualFile[] javaFiles = this.taskFilesService.getJavaFilesForTask(task).toArray(new VirtualFile[0]);
                     CompilerManager.getInstance(this.pluginRegistry.getCurrentProject())
                        .compile(
                           javaFiles,
                           (aborted, errors, warnings, compileContext) -> JavaRunSetup.onCompiled(
                              JavaRunSetup.afterCompile(task.getNormalizedKey(), aborted, errors),
                              () -> ApplicationManager.getApplication().runReadAction(() -> {
                                 try {
                                    JavaRunConfiguration applicationConfiguration = this.getApplicationConfiguration(task, javaFiles);
                                    if (Objects.isNull(applicationConfiguration)) {
                                       return;
                                    }

                                    applicationConfiguration.setVMParameters("-Dfile.encoding=UTF-8");
                                    if (settings.getProfessionOrUnknown() == ProfessionInfo.KOTLIN) {
                                       MakeBeforeRunTask beforeRunTask = new MakeBeforeRunTask();
                                       applicationConfiguration.setBeforeRunTasks(Lists.newArrayList(new BeforeRunTask[]{beforeRunTask}));
                                    }

                                    Executor runExecutor = DefaultDebugExecutor.getDebugExecutorInstance();
                                    ExecutionEnvironmentBuilder environmentBuilder = ExecutionEnvironmentBuilder.create(runExecutor, applicationConfiguration);

                                    try {
                                       environmentBuilder.buildAndExecute();
                                    } catch (ExecutionException e) {
                                       this.logger.log(Level.SEVERE, "Error during debug execution", e);
                                    }
                                 } catch (Throwable throwable) {
                                    this.logger.log(Level.SEVERE, "Task run failed", throwable);
                                 }
                              }),
                              () -> this.explainCompileErrors(task, javaFiles, compileContext)
                           )
                        );
                  }
               );
         }
      }
   }

   private boolean pythonCourseInIdea(Task task) {
      if (task != null && RunRoute.of(task.getNormalizedKey(), PluginPlatform.INTELLIJ) == RunRoute.Exit.ELSEWHERE) {
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         PluginNotifications.warnOnce("run.environment", localizer.getString("run.pycharm.only.title"), localizer.getString("run.pycharm.only"));
         MentorRunWatch.refused(
            this.pluginRegistry.getCurrentProject(), "wrong_ide", localizer.getString("run.pycharm.only.title"), localizer.getString("run.pycharm.only")
         );
         return true;
      } else {
         return false;
      }
   }

   private void explainCompileErrors(Task task, VirtualFile[] javaFiles, CompileContext context) {
      if (!this.withoutJdk(task, javaFiles)) {
         JavaCompileErrors errors = (JavaCompileErrors)ApplicationManager.getApplication().getService(JavaCompileErrors.class);
         if (errors != null) {
            errors.explain(this.pluginRegistry.getCurrentProject(), task.getNormalizedKey(), task.getTitle(), context);
         }
      }
   }

   public JavaRunConfiguration getApplicationConfiguration(Task task, VirtualFile[] javaFiles) {
      JavaRunConfiguration applicationConfiguration = new JavaRunConfiguration(task.getTitle(), this.pluginRegistry.getCurrentProject());
      PsiClass mainClass = LanguageServiceCast.asOrNull(this.taskFilesService.getEntryPoint(task), PsiClass.class);
      if (Objects.isNull(mainClass)) {
         String pattern = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("run.failed.pattern");
         if (!this.withoutJdk(task, javaFiles)) {
            PluginNotifications.warn("Main Method not Found", String.format(pattern, HtmlSafeText.escape(task.getTitle())));
            MentorRunWatch.refused(
               this.pluginRegistry.getCurrentProject(), "no_entry", "Main Method not Found", String.format(pattern, HtmlSafeText.escape(task.getTitle()))
            );
         }

         return null;
      } else {
         applicationConfiguration.setMainClass(mainClass);
         return applicationConfiguration;
      }
   }

   private boolean withoutJdk(Task task, VirtualFile[] javaFiles) {
      JavaRunJdk jdk = (JavaRunJdk)ApplicationManager.getApplication().getService(JavaRunJdk.class);
      return jdk != null && jdk.explain(this.pluginRegistry.getCurrentProject(), task.getNormalizedKey(), javaFiles);
   }
}
