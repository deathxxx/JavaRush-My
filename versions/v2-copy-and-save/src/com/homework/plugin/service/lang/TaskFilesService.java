package com.homework.plugin.service.lang;

import com.homework.plugin.client.FileProtocol;
import com.homework.plugin.client.FilesAnswer;
import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.TaskFileInfo;
import com.homework.plugin.client.dto.TaskTemplateInfo;
import com.homework.plugin.client.dto.v2.TaskFilesV2;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.FileProtocolProject;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.shared.SharedFiles;
import com.homework.plugin.task.EntryPointChoice;
import com.homework.plugin.task.PackagePath;
import com.homework.plugin.task.PythonEntryPoint;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskFolder;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.SafeCallback;
import com.homework.plugin.util.VfsLookup;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileTypes.FileTypeRegistry;
import com.intellij.openapi.fileTypes.INativeFileType;
import com.intellij.openapi.util.SystemInfo;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileVisitor;
import com.intellij.openapi.vfs.VirtualFileVisitor.Option;
import com.intellij.psi.PsiElement;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.apache.commons.io.FileUtils;
import org.jetbrains.annotations.NotNull;

public interface TaskFilesService {
   Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   Set<String> images = TaskFileBytes.V1_DOUBLE_BASE64;

   static PluginProjectService pluginProjectService() {
      return (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
   }

   default TaskFileInfo[] getTaskFileInfos(Task task) {
      return this.getTaskFileInfos(task, sizeLimited -> {}, sent -> {});
   }

   default TaskFileInfo[] getTaskFileInfos(Task task, Consumer<List<String>> sizeLimited, Consumer<List<SentFile>> sent) {
      return SolutionCollector.collectV1(
         this.getTaskFilesRootPath(task), task.getNormalizedKey(), task.getKey(), task.getQuestTitle(), this.solutionSource(), sizeLimited, sent
      );
   }

   default SolutionCollector.CollectedV2 getTaskFilesV2(Task task) {
      return SolutionCollector.collectV2(this.getTaskFilesRootPath(task), task.getNormalizedKey(), task.getKey(), task.getQuestTitle(), this.solutionSource());
   }

   default SolutionCollector.Source solutionSource() {
      return new SolutionCollector.Source(pluginProjectService().getSourceFilesPath(), SharedFiles::directoryName, path -> {
         VirtualFile virtualFile = VfsLookup.refreshAndFind(path);
         if (virtualFile == null) {
            return null;
         } else if (VfsLookup.isStale(virtualFile, path)) {
            VfsLookup.refreshLater(virtualFile);
            return SentSolutionFiles.readRegularFile(path, 20971520L);
         } else {
            return virtualFile.contentsToByteArray();
         }
      }, LOG);
   }

   default VirtualFile getTaskFilesRootVirtualFile(Task task) {
      return VfsLookup.refreshAndFind(this.getTaskFilesRootPath(task));
   }

   default Path getTaskFilesRootPath(Task task) {
      return Paths.get(pluginProjectService().getSourceFilesPath().toString(), task.getNormalizedKey().replaceAll("\\.", "/"));
   }

   default void downloadTaskFiles(Task task, BiConsumer<FilesAnswer, Throwable> callback) {
      PluginHttpClient client = PluginHttpClient.getInstance();
      CompletableFuture<FilesAnswer> taskFiles = client.getTaskFiles(task.getKey(), FileProtocol.asksV2OnFiles());
      if (Objects.isNull(taskFiles)) {
         LOG.log(Level.SEVERE, String.format("Task files for task %s is null.", task.getKey()));
      } else {
         LOG.log(Level.INFO, String.format("Task files for task %s received.", task.getKey()));
         taskFiles.whenComplete(SafeCallback.guarded("task files for " + task.getKey(), LOG, callback));
      }
   }

   default boolean deleteTaskFiles(Task task) {
      Path destinationPath = pluginProjectService().getSourceFilesPath();
      String packageName = this.taskKeyToPackageName(task.getNormalizedKey());
      Path packagePath = Path.of(destinationPath.toString(), packageName);
      if (Files.exists(packagePath)) {
         TaskFolderRemoval.Result removal = TaskFolderRemoval.remove(packagePath, folder -> FileUtils.deleteDirectory(folder.toFile()));
         if (!removal.outcome().readyForTemplate()) {
            LOG.log(
               Level.SEVERE, String.format("Error while deleting task %s files from the disk in %s directory.", task.getKey(), packagePath), removal.failure()
            );
            return false;
         }

         if (removal.failure() != null) {
            LOG.log(Level.INFO, "Task " + task.getKey() + " files are deleted, the folder itself is left (" + removal.outcome() + "): " + removal.failure());
         }

         try {
            VfsLookup.refreshAndFind(packagePath);
         } catch (Exception e) {
            Failures.logUnlessCancelled(LOG, "Task " + task.getKey() + " files are deleted, the IDE is not told yet", e);
         }
      }

      return true;
   }

   default boolean isTaskFilesExists(Task task) {
      return this.taskFolder(task) == TaskFolder.FILES;
   }

   default TaskFolder taskFolder(Task task) {
      Path sourceFilesPath = pluginProjectService().getSourceFilesPath();
      return TaskFolder.of(Path.of(sourceFilesPath.toString(), this.taskKeyToPackageName(task.getNormalizedKey())));
   }

   default void saveFilesOnDisk(TaskTemplateInfo taskTemplateInfo, Task task, boolean forceCreateDir) {
      Path destinationPath = pluginProjectService().getSourceFilesPath();
      String packageName = this.taskKeyToPackageName(task.getNormalizedKey());
      Path packagePath = Path.of(destinationPath.toString(), packageName);
      if (!this.isTaskFilesExists(task)) {
         try {
            Files.createDirectories(packagePath);
            TaskFileInfo[] files = taskTemplateInfo.files;

            for (TaskFileInfo file : files) {
               Files.createDirectories(Path.of(destinationPath.toString(), this.getFilePath(task, file)).getParent());
               Path createdFile = Files.createFile(Path.of(destinationPath.toString(), this.getFilePath(task, file)));
               Files.write(createdFile, TaskFileBytes.decodeV1(createdFile, file.content));
               TaskFileModes.applyAfterWrite(task.getNormalizedKey(), createdFile, LOG);
               VfsLookup.refreshAndFind(createdFile);
            }

            LOG.log(Level.INFO, String.format("Task file for task %s saved on disk in %s directory.", task.getKey(), packagePath));
         } catch (IOException e) {
            LOG.log(Level.SEVERE, String.format("Error while saving task %s files on disk in %s directory.", task.getKey(), packagePath), e);
         }
      }
   }

   default boolean saveFilesOnDiskHard(TaskTemplateInfo taskTemplateInfo, Task task, boolean forceCreateDir) {
      Path destinationPath = pluginProjectService().getSourceFilesPath();
      String packageName = this.taskKeyToPackageName(task.getNormalizedKey());
      Path packagePath = Path.of(destinationPath.toString(), packageName);

      try {
         Files.createDirectories(packagePath);
         TaskFileInfo[] files = taskTemplateInfo.files;

         for (TaskFileInfo file : files) {
            Files.createDirectories(Path.of(destinationPath.toString(), this.getFilePath(task, file)).getParent());
            Files.deleteIfExists(Path.of(destinationPath.toString(), this.getFilePath(task, file)));
            Path absolutePath = Path.of(destinationPath.toString(), this.getFilePath(task, file));
            Path createdFile = Files.createFile(absolutePath);
            Files.write(createdFile, TaskFileBytes.decodeV1(absolutePath, file.content));
            TaskFileModes.applyAfterWrite(task.getNormalizedKey(), createdFile, LOG);
            VfsLookup.refreshAndFind(absolutePath);
         }

         LOG.log(Level.INFO, String.format("Task file for task %s Override on disk in %s directory.", task.getKey(), packagePath));
         return true;
      } catch (IOException e) {
         LOG.log(Level.SEVERE, String.format("Error while saving task %s files on disk in %s directory.", task.getKey(), packagePath), e);
         return false;
      }
   }

   default List<PartFolderWrite.Incoming> incomingFiles(TaskTemplateInfo taskTemplateInfo, Task task) {
      Path destinationPath = pluginProjectService().getSourceFilesPath();
      List<PartFolderWrite.Incoming> result = new ArrayList<>();

      for (TaskFileInfo file : taskTemplateInfo.files) {
         Path target = Path.of(destinationPath.toString(), this.getFilePath(task, file));
         byte[] content = TaskFileBytes.decodeV1(target, file.content);
         result.add(new PartFolderWrite.Incoming(target, content));
      }

      return result;
   }

   default PartFolderWrite.Outcome saveMissingFilesOnDisk(TaskTemplateInfo taskTemplateInfo, Task task) {
      PartFolderWrite.Outcome outcome = PartFolderWrite.writeMissing(
         this.incomingFiles(taskTemplateInfo, task), PartFolderWrite.savedAtMillis(taskTemplateInfo.updatedTime), written -> {
            TaskFileModes.applyAfterWrite(task.getNormalizedKey(), written, LOG);
            VfsLookup.refreshAndFind(written);
         }
      );
      LOG.log(
         outcome.failure() == null ? Level.INFO : Level.SEVERE,
         String.format(
            "Task files of %s: %d missing written, %d differ, %d older than the server save%s",
            task.getKey(),
            outcome.created().size(),
            outcome.differing().size(),
            outcome.stale().size(),
            outcome.failure() == null ? "" : "; write failed: " + outcome.failure()
         )
      );
      return outcome;
   }

   default V2Layout.Outcome saveFilesOnDiskV2(TaskFilesV2 answer, Task task) {
      return V2Layout.layOut(
         answer.files,
         pluginProjectService().getSourceFilesPath(),
         this.getTaskFilesRootPath(task),
         this.placementV2(task),
         SystemInfo.isWindows,
         this.afterWriteV2(task),
         LOG
      );
   }

   default Function<String, String> placementV2(Task task) {
      return serverPath -> {
         TaskFileInfo record = new TaskFileInfo();
         record.path = serverPath;
         return this.getFilePath(task, record);
      };
   }

   default Consumer<Path> afterWriteV2(Task task) {
      return written -> {
         TaskFileModes.applyAfterWrite(task.getNormalizedKey(), written, LOG);
         VfsLookup.refreshAndFind(written);
      };
   }

   default V2Layout.Plan planV2(TaskFilesV2 answer, Task task) {
      return V2Layout.plan(
         answer.files, pluginProjectService().getSourceFilesPath(), this.getTaskFilesRootPath(task), this.placementV2(task), SystemInfo.isWindows, LOG
      );
   }

   default PartWriteV2.Outcome saveMissingFilesOnDiskV2(TaskFilesV2 answer, Task task) {
      PartWriteV2.Outcome outcome = PartWriteV2.writeMissing(
         this.planV2(answer, task), PartFolderWrite.savedAtMillis(answer.updatedTime), System.currentTimeMillis(), this.afterWriteV2(task), LOG
      );
      LOG.log(outcome.failure() == null ? Level.INFO : Level.SEVERE, "v2 files of " + task.getKey() + " (missing only): " + outcome.describe());
      return outcome;
   }

   default PartWriteV2.Outcome saveFilesOnDiskHardV2(V2Layout.Plan plan, Map<Path, Path> staged, Task task) {
      PartWriteV2.Outcome outcome = PartWriteV2.writeHard(plan, staged, System.currentTimeMillis(), this.afterWriteV2(task), LOG);
      LOG.log(outcome.failure() == null ? Level.INFO : Level.SEVERE, "v2 files of " + task.getKey() + " (override): " + outcome.describe());
      return outcome;
   }

   default String taskKeyToPackageName(String taskKey) {
      return taskKey.replaceAll("\\.", "/");
   }

   default List<VirtualFile> getJavaFilesForTask(final Task task) {
      final VirtualFile taskFilesRootVirtualFile = this.getTaskFilesRootVirtualFile(task);
      final List<VirtualFile> result = new ArrayList<>();
      if (taskFilesRootVirtualFile == null) {
         return result;
      }

      VfsUtil.visitChildrenRecursively(taskFilesRootVirtualFile, new VirtualFileVisitor<VirtualFile>(new Option[0]) {
         public boolean visitFile(@NotNull VirtualFile file) {
            if (TaskFolderWalk.skips(task.getNormalizedKey(), taskFilesRootVirtualFile, file)) {
               return false;
            }

            if (TaskFilesService.this.isJavaFile(file)) {
               result.add(file);
            }

            return super.visitFile(file);
         }
      });
      return result;
   }

   default List<VirtualFile> getKotlinFilesForTask(Task task) {
      VirtualFile taskFilesRootVirtualFile = this.getTaskFilesRootVirtualFile(task);
      final List<VirtualFile> result = new ArrayList<>();
      if (taskFilesRootVirtualFile == null) {
         return result;
      }

      VfsUtil.visitChildrenRecursively(taskFilesRootVirtualFile, new VirtualFileVisitor<VirtualFile>(new Option[0]) {
         public boolean visitFile(@NotNull VirtualFile file) {
            if (TaskFilesService.this.isKotlinFile(file)) {
               result.add(file);
            }

            return super.visitFile(file);
         }
      });
      return result;
   }

   default List<VirtualFile> getHtmlFilesForTask(Task task) {
      return this.entryPointFiles(task, this::isHtmlFile);
   }

   default List<VirtualFile> getSqlFilesForTask(Task task) {
      return this.entryPointFiles(task, this::isSqlFile);
   }

   default List<VirtualFile> getPythonFilesForTask(Task task) {
      return this.entryPointFiles(task, this::isPythonFile);
   }

   default List<VirtualFile> getJavaEntryPointFiles(Task task) {
      return this.entryPointFiles(task, this::isJavaFile);
   }

   default List<VirtualFile> getAllEntryPointFiles(Task task) {
      return this.entryPointFiles(task, file -> true);
   }

   default Map<String, VirtualFile> getPython2026FilesForTask(Task task) {
      Map<String, VirtualFile> result = new LinkedHashMap<>();
      VirtualFile root = this.getTaskFilesRootVirtualFile(task);

      for (VirtualFile file : this.entryPointFiles(task, root, this::isPythonFile, PythonEntryPoint::isSkippedDirectory)) {
         String relative = VfsUtilCore.getRelativePath(file, root);
         if (relative != null) {
            result.put(relative, file);
         }
      }

      return result;
   }

   default List<VirtualFile> entryPointFiles(Task task, Predicate<VirtualFile> wanted) {
      return this.entryPointFiles(task, this.getTaskFilesRootVirtualFile(task), wanted, folder -> false);
   }

   default List<VirtualFile> entryPointFiles(Task task, VirtualFile root, Predicate<VirtualFile> wanted, Predicate<String> alsoSkipsFolder) {
      return root == null
         ? new ArrayList<>()
         : TaskFolderWalk.entryFiles(task.getNormalizedKey(), root, this.getTaskFilesRootPath(task), wanted, alsoSkipsFolder);
   }

   default List<VirtualFile> getAllFilesForTask(Task task) {
      VirtualFile taskFilesRootVirtualFile = this.getTaskFilesRootVirtualFile(task);
      final List<VirtualFile> result = new ArrayList<>();
      if (taskFilesRootVirtualFile == null) {
         return result;
      }

      VfsUtil.visitChildrenRecursively(taskFilesRootVirtualFile, new VirtualFileVisitor<VirtualFile>(new Option[0]) {
         public boolean visitFile(@NotNull VirtualFile file) {
            if (!file.isDirectory()) {
               result.add(file);
            }

            return super.visitFile(file);
         }
      });
      return result;
   }

   default VirtualFile getFirstFile(Task task) {
      VirtualFile taskFilesRootVirtualFile = this.getTaskFilesRootVirtualFile(task);
      if (taskFilesRootVirtualFile == null) {
         return null;
      }

      List<VirtualFile> files = EntryPointBinaries.without(
         task.getNormalizedKey(),
         this.entryPointFiles(task, taskFilesRootVirtualFile, file -> true, folder -> false),
         file -> VfsUtilCore.getRelativePath(file, taskFilesRootVirtualFile)
      );
      FileTypeRegistry types = FileTypeRegistry.getInstance();
      String chosen = EntryPointChoice.choose(
         files.stream().<String>map(VirtualFile::getName).toList(), name -> types.getFileTypeByFileName(name) instanceof INativeFileType
      );
      return chosen == null ? null : files.stream().filter(file -> file.getName().equals(chosen)).findFirst().orElse(null);
   }

   default void rememberBinaryEntryCandidates(Task task) {
      EntryPointBinaries.remember(
         task.getNormalizedKey(),
         FileProtocolProject.sendsV2(LOG) ? EntryPointBinaries.scan(task.getNormalizedKey(), this.getTaskFilesRootPath(task)) : Set.of()
      );
   }

   default List<VirtualFile> filesToOpenOnSelect(Task task) {
      List<String> named = TaskProfileRows.forKey(task.getNormalizedKey()).openOnSelect();
      if (!named.isEmpty()) {
         Path root = this.getTaskFilesRootPath(task);
         List<String> rootFiles = new ArrayList<>();

         try (Stream<Path> children = Files.list(root)) {
            children.filter(x$0 -> Files.isRegularFile(x$0)).forEach(child -> rootFiles.add(child.getFileName().toString()));
            named.stream().filter(namex -> namex.contains("/") && Files.isRegularFile(root.resolve(namex))).forEach(rootFiles::add);
         } catch (IOException | RuntimeException var11) {
         }

         List<VirtualFile> chosen = new ArrayList<>();

         for (String name : EntryPointChoice.onSelect(named, rootFiles)) {
            VirtualFile file = VfsLookup.refreshAndFind(root.resolve(name));
            if (file != null) {
               chosen.add(file);
            }
         }

         if (!chosen.isEmpty()) {
            return chosen;
         }
      }

      VirtualFile entry = this.getEntryPointFile(task);
      return entry == null ? List.of() : List.of(entry);
   }

   default boolean isBinaryFile(Path file) {
      return TaskFileBytes.isDoubleBase64V1(file);
   }

   default boolean isJavaFile(VirtualFile virtualFile) {
      return "java".equals(virtualFile.getExtension());
   }

   default boolean isKotlinFile(VirtualFile virtualFile) {
      return "kt".equals(virtualFile.getExtension());
   }

   default boolean isHtmlFile(VirtualFile virtualFile) {
      return "html".equals(virtualFile.getExtension()) || "htmlx".equals(virtualFile.getExtension());
   }

   default boolean isSqlFile(VirtualFile virtualFile) {
      return "sql".equals(virtualFile.getExtension()) || "sql".equals(virtualFile.getExtension());
   }

   default boolean isPythonFile(VirtualFile virtualFile) {
      return virtualFile != null && "py".equals(virtualFile.getExtension());
   }

   PsiElement getEntryPoint(Task var1);

   VirtualFile getEntryPointFile(Task var1);

   default String getPackageNameForTreeView(VirtualFile virtualFile) {
      String forTree = PackagePath.forTreeView(virtualFile.getPath(), pluginProjectService().getSourceFilesPath().toString());
      return forTree != null ? forTree : virtualFile.getName();
   }

   String getFilePath(Task var1, TaskFileInfo var2);

   void postSaveFilesAction(Task var1, Task var2);

   default void taskFilesReady(Task task) {
   }
}
