package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.lang.TaskFolderWalk;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskOnlyBuild;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.WriteIntent;
import com.intellij.execution.application.ApplicationConfiguration;
import com.intellij.execution.configurations.RunConfiguration;
import com.intellij.execution.scratch.JavaScratchConfiguration;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.compiler.CompileScope;
import com.intellij.openapi.compiler.CompilerManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ModuleRootManager;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileVisitor;
import com.intellij.openapi.vfs.VirtualFileVisitor.Option;
import com.intellij.psi.JavaPsiFacade;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiFile;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.task.ModuleBuildTask;
import com.intellij.task.ModuleFilesBuildTask;
import com.intellij.task.ModuleResourcesBuildTask;
import com.intellij.task.ProjectTask;
import com.intellij.task.ProjectTaskContext;
import com.intellij.task.ProjectTaskRunner;
import com.intellij.task.ProjectTaskRunner.Result;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.concurrency.AsyncPromise;
import org.jetbrains.concurrency.Promise;

public final class JavaTaskOnlyBuild extends ProjectTaskRunner {
   private static final Key<JavaTaskOnlyBuild.Plan> PLAN = Key.create("javarush.task-only-build.plan");
   private static final Set<AsyncPromise<Result>> PENDING = ConcurrentHashMap.newKeySet();

   public boolean canRun(@NotNull ProjectTask projectTask) {
      return false;
   }

   public boolean canRun(@NotNull Project project, @NotNull ProjectTask projectTask, @Nullable ProjectTaskContext context) {
      if (PluginUnload.unloading()) {
         return false;
      }

      try {
         JavaTaskOnlyBuild.Plan plan = plan(project, projectTask, context);
         if (plan == null) {
            return false;
         }

         context.putUserData(PLAN, plan);
         log("Build before run compiles only the task folder " + plan.folder() + " (" + plan.files().length + " files)", null);
         return true;
      } catch (ProcessCanceledException e) {
         throw e;
      } catch (RuntimeException | LinkageError e) {
         log("Task-only build is not decided; the platform builds the module", e);
         return false;
      }
   }

   private static JavaTaskOnlyBuild.Plan plan(Project project, ProjectTask projectTask, ProjectTaskContext context) {
      if (!(context != null && projectTask instanceof ModuleBuildTask build)
         || projectTask instanceof ModuleFilesBuildTask
         || projectTask instanceof ModuleResourcesBuildTask
         || !TaskOnlyBuild.enabled(System.getProperty("javarush.plugin.task-only-build"))) {
         return null;
      } else if (!TaskOnlyBuild.buildBeforeRun(build.isIncrementalBuild(), build.isIncludeDependentModules(), build.isIncludeRuntimeDependencies())) {
         return null;
      } else if (!(context.getRunConfiguration() instanceof ApplicationConfiguration application && !(application instanceof JavaScratchConfiguration))) {
         return null;
      } else if (!ApplicationManager.getApplication().isDispatchThread()
         && !project.isDisposed()
         && !DumbService.isDumb(project)
         && project == ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject()) {
         String main = application.getMainClassName();
         if (main != null && !main.isBlank()) {
            Module module = build.getModule();
            String own = (String)context.getUserData(JavaTaskOnlyLaunch.FILE);
            String launch = own != null ? own : JavaTaskOnlyLaunch.of(application);
            return (JavaTaskOnlyBuild.Plan)ReadAction.nonBlocking(
                  () -> !project.isDisposed() && !module.isDisposed() ? planUnderRead(project, module, main, launch) : null
               )
               .executeSynchronously();
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static JavaTaskOnlyBuild.Plan planUnderRead(Project project, Module module, String main, String launch) {
      JavaTaskOnlyBuild.Located located = locate(project, module, main, launch);
      if (located == null) {
         return null;
      } else {
         final String normalizedKey = located.folder().equals(located.currentFolder()) && located.current() != null
            ? located.current().getNormalizedKey()
            : located.folder().replace('/', '.');
         final VirtualFile folder = located.root().findFileByRelativePath(located.folder());
         if (folder != null && folder.isDirectory()) {
            final List<VirtualFile> files = new ArrayList<>();
            VfsUtil.visitChildrenRecursively(folder, new VirtualFileVisitor<VirtualFile>(new Option[0]) {
               public boolean visitFile(@NotNull VirtualFile file) {
                  if (TaskFolderWalk.skips(normalizedKey, folder, file)) {
                     return false;
                  }

                  if (!file.isDirectory() && "java".equals(file.getExtension())) {
                     files.add(file);
                  }

                  return true;
               }
            });
            boolean hasMain = files.stream().anyMatch(file -> located.mainFiles().contains(VfsUtilCore.getRelativePath(file, located.root(), '/')));
            return hasMain ? new JavaTaskOnlyBuild.Plan(located.folder(), files.toArray(VirtualFile.EMPTY_ARRAY)) : null;
         } else {
            return null;
         }
      }
   }

   static JavaTaskOnlyBuild.Located locate(Project project, Module module, String main, String launch) {
      Path src = ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).getSourceFilesPath();
      VirtualFile root = null;

      for (VirtualFile sourceRoot : ModuleRootManager.getInstance(module).getSourceRoots(false)) {
         if (Path.of(sourceRoot.getPath()).equals(src)) {
            root = sourceRoot;
         }
      }

      if (root == null) {
         return null;
      }

      List<String> mainFiles = new ArrayList<>();

      for (PsiClass candidate : JavaPsiFacade.getInstance(project).findClasses(main, GlobalSearchScope.moduleScope(module))) {
         PsiFile file = candidate.getContainingFile();
         VirtualFile virtualFile = file == null ? null : file.getVirtualFile();
         String relative = virtualFile == null ? null : VfsUtilCore.getRelativePath(virtualFile, root, '/');
         if (relative == null) {
            return null;
         }

         mainFiles.add(relative);
      }

      Task current = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).peekCurrentTask();
      String currentFolder = currentFolder(current, src);
      String folder = TaskOnlyBuild.folder(mainFiles, currentFolder, TaskOnlyBuild.underRoot(root.getPath(), launch));
      if (folder == null) {
         return null;
      }

      List<String> inFolder = mainFiles.stream().filter(file -> file.startsWith(folder + "/")).toList();
      VirtualFile finalRoot = root;

      for (String mainFile : inFolder) {
         if (TaskOnlyBuild.buildScriptOnPath(folder, mainFile, relative -> finalRoot.findFileByRelativePath(relative) != null)) {
            return null;
         }
      }

      return inFolder.isEmpty() ? null : new JavaTaskOnlyBuild.Located(root, inFolder, folder, current, currentFolder);
   }

   private static String currentFolder(Task current, Path src) {
      if (current == null) {
         return null;
      }

      TaskFilesService files = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(TaskFilesService.class);
      Path folder = files == null ? null : files.getTaskFilesRootPath(current);
      return folder != null && folder.startsWith(src) && !folder.equals(src) ? src.relativize(folder).toString().replace('\\', '/') : null;
   }

   @NotNull
   public Promise<Result> run(@NotNull Project project, @NotNull ProjectTaskContext context, ProjectTask @NotNull ... tasks) {
      if (tasks == null) {
         $$$reportNull$$$0(5);
      }

      AsyncPromise<Result> promise = new AsyncPromise();
      JavaTaskOnlyBuild.Plan plan = (JavaTaskOnlyBuild.Plan)context.getUserData(PLAN);
      if (plan == null) {
         promise.setResult(new JavaTaskOnlyBuild.Outcome(false, true));
         return promise;
      } else {
         PENDING.add(promise);
         promise.onProcessed(result -> PENDING.remove(promise));
         if (PluginUnload.unloading()) {
            promise.setResult(new JavaTaskOnlyBuild.Outcome(true, false));
            return promise;
         } else {
            RunConfiguration configuration = context.getRunConfiguration();
            ApplicationManager.getApplication()
               .invokeLater(
                  () -> {
                     try {
                        if (project.isDisposed()) {
                           promise.setResult(new JavaTaskOnlyBuild.Outcome(true, false));
                           return;
                        }

                        CompilerManager compiler = CompilerManager.getInstance(project);
                        CompileScope scope = compiler.createFilesCompileScope(plan.files());
                        if (configuration != null) {
                           scope.putUserData(CompilerManager.RUN_CONFIGURATION_KEY, configuration);
                           scope.putUserData(CompilerManager.RUN_CONFIGURATION_TYPE_ID_KEY, configuration.getType().getId());
                        }

                        WriteIntent.run(
                           () -> compiler.compile(
                              scope, (aborted, errors, warnings, compileContext) -> promise.setResult(new JavaTaskOnlyBuild.Outcome(aborted, errors > 0))
                           )
                        );
                     } catch (ProcessCanceledException e) {
                        promise.setResult(new JavaTaskOnlyBuild.Outcome(true, false));
                     } catch (RuntimeException | LinkageError e) {
                        log("Task-only build of " + plan.folder() + " failed to start", e);
                        promise.setResult(new JavaTaskOnlyBuild.Outcome(false, true));
                     }
                  },
                  ModalityState.defaultModalityState(),
                  PluginUnload.EXPIRED
               );
            return promise;
         }
      }
   }

   private static void log(String message, Throwable e) {
      try {
         ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger().log(Level.INFO, message, e);
      } catch (RuntimeException | LinkageError var3) {
      }
   }

   static {
      PluginUnload.onUnload(() -> {
         for (AsyncPromise<Result> promise : List.copyOf(PENDING)) {
            promise.setResult(new JavaTaskOnlyBuild.Outcome(true, false));
         }

         PENDING.clear();
      });
   }

   record Located(VirtualFile root, List<String> mainFiles, String folder, Task current, String currentFolder) {
   }

   private record Outcome(boolean isAborted, boolean hasErrors) implements Result {
   }

   record Plan(String folder, VirtualFile[] files) {
   }
}
