package com.homework.plugin.service;

import com.homework.plugin.client.FileProtocol;
import com.homework.plugin.client.FilesAnswer;
import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.TaskFileInfo;
import com.homework.plugin.client.dto.TaskTemplateInfo;
import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.client.dto.v2.TaskFilesV2;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.SolutionView;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.PartKey;
import com.homework.plugin.task.SolutionFileName;
import com.homework.plugin.task.Task;
import com.homework.plugin.toolwindow.filestree.TaskFilesVisibility;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.BusyFlag;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.SafeCallback;
import com.intellij.diff.DiffContentFactory;
import com.intellij.diff.DiffManager;
import com.intellij.diff.contents.DiffContent;
import com.intellij.diff.requests.DiffRequest;
import com.intellij.diff.requests.SimpleDiffRequest;
import com.intellij.diff.util.DiffUserDataKeys;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.ex.dummy.DummyFileSystem;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.commons.codec.binary.Base64;

public final class CorrectSolutionService {
   private final TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
   private final PluginRegistry projectService = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final BusyFlag busy = new BusyFlag();

   public void showCorrectSolution() {
      Task currentTask = this.taskDispatcher.getCurrentTask();
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      if (Objects.isNull(currentTask)) {
         this.LOG.log(Level.WARNING, "Couldn't show correct solution, because current task is null.");
         PluginNotifications.warn(localizer.getString("window.error.title"), localizer.getString("task.not.selected"));
      } else {
         Project currentProject = this.projectService.getCurrentProject();
         if (Objects.isNull(currentProject)) {
            this.LOG.log(Level.WARNING, "Couldn't show correct solution, because current project is null.");
            PluginNotifications.warn(localizer.getString("window.error.title"), localizer.getString("project.not.selected"));
         } else if (!SolutionReveal.confirmed(currentProject, localizer)) {
            this.LOG.log(Level.INFO, "Correct solution for " + currentTask.getKey() + " is not shown: the student declined");
         } else {
            long ticket = this.busy.tryAcquire();
            if (ticket == 0L) {
               this.LOG.log(Level.INFO, "Correct solution is already being requested; the click is ignored");
            } else {
               boolean releaseIsPassedOn = false;

               try {
                  CompletableFuture<FilesAnswer> correctSolution = PluginHttpClient.getInstance()
                     .getCorrectSolution(currentTask.getKey(), FileProtocol.asksV2OnFiles());
                  if (!Objects.isNull(correctSolution)) {
                     correctSolution.whenComplete(SafeCallback.guarded("correct solution for " + currentTask.getKey(), this.LOG, (answer, throwable) -> {
                        try {
                           if (Objects.nonNull(throwable)) {
                              this.LOG.log(Level.SEVERE, "Error while retrieving correct solution for task " + currentTask.getKey(), throwable);
                              this.showFailure(localizer, currentTask);
                              return;
                           }

                           if (answer instanceof FilesAnswer.V1 v1) {
                              this.showV1(currentTask, currentProject, v1.template(), localizer);
                           } else if (answer instanceof FilesAnswer.V2 v2) {
                              this.showV2(currentTask, currentProject, v2.answer(), localizer);
                           } else {
                              this.LOG.log(Level.WARNING, "Correct solution for " + currentTask.getKey() + " is not shown: " + FilesAnswer.describe(answer));
                              this.showFailure(localizer, currentTask);
                           }
                        } finally {
                           this.busy.release(ticket);
                        }
                     }));
                     releaseIsPassedOn = true;
                     return;
                  }

                  this.LOG.log(Level.SEVERE, String.format("Correct solution for task %s is null", currentTask.getKey()));
                  this.showFailure(localizer, currentTask);
               } finally {
                  if (!releaseIsPassedOn) {
                     this.busy.release(ticket);
                  }
               }
            }
         }
      }
   }

   private void showV1(Task currentTask, Project currentProject, TaskTemplateInfo taskTemplateInfo, LocalizationService localizer) {
      try {
         ApplicationManager.getApplication()
            .invokeLater(
               () -> ApplicationManager.getApplication()
                  .runWriteAction(
                     () -> {
                        try {
                           VirtualFile userFiles = this.taskFilesService.getTaskFilesRootVirtualFile(currentTask);
                           VirtualFile userDummyFiles = this.userFilesToDummyVirtualFile(userFiles);
                           PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
                              .getService(PersistentStateComponent.class);
                           String normalizedKey = currentTask.getNormalizedKey();
                           String correctSolutionFileName = SolutionFileName.forKey(normalizedKey, settings.getProfessionOrUnknown());
                           VirtualFile correctSolutionDummyFile = this.templateToDummyVirtualFile(taskTemplateInfo, "Correct solution", correctSolutionFileName);
                           DiffContentFactory factory = DiffContentFactory.getInstance();
                           DiffContent userSolutionContent = factory.create(currentProject, userDummyFiles);
                           DiffContent correctSolutionContent = factory.create(currentProject, correctSolutionDummyFile);
                           DiffRequest diffRequest = new SimpleDiffRequest(
                              "Compare User and Correct Solution", userSolutionContent, correctSolutionContent, "User solution", "Correct solution"
                           );
                           diffRequest.putUserData(DiffUserDataKeys.CONTEXT_ACTIONS, List.copyOf(InsertSolutionAction.forDiff(currentProject, currentTask, correctSolutionDummyFile)));
                           DiffManager.getInstance().showDiff(currentProject, diffRequest);
                           this.LOG.log(Level.INFO, String.format("DiffManager for task %s shown.", currentTask.getKey()));
                        } catch (Exception e) {
                           this.LOG.log(Level.SEVERE, "Error while creating DiffRequest content for task " + currentTask.getKey(), e);
                        }
                     }
                  ),
               PluginUnload.EXPIRED
            );
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while creating DiffRequest content for task " + currentTask.getKey(), e);
         this.showFailure(localizer, currentTask);
      }
   }

   private void showV2(Task currentTask, Project currentProject, TaskFilesV2 answer, LocalizationService localizer) {
      FileProtocolProject.markV2(this.LOG);
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      String folder = PartKey.withoutSuffix(SolutionFileName.forKey(currentTask.getNormalizedKey(), settings.getProfessionOrUnknown())).replaceAll("\\.", "/");
      SolutionView.Prepared prepared = SolutionView.prepare(
         answer.files,
         folder,
         settings.getProfessionOrUnknown() == ProfessionInfo.JAVA_MARATHON,
         size -> String.format(localizer.getString("file.protocol.solution.link"), size),
         localizer.getString("file.protocol.solution.bad")
      );

      try {
         ApplicationManager.getApplication()
            .invokeLater(
               () -> ApplicationManager.getApplication()
                  .runWriteAction(
                     () -> {
                        try {
                           VirtualFile userFiles = this.taskFilesService.getTaskFilesRootVirtualFile(currentTask);
                           VirtualFile userDummyFiles = this.userFilesToDummyVirtualFileV2(userFiles, prepared.skipInUserCopy());
                           VirtualFile correctSolutionDummyFile = preparedToDummyVirtualFile(prepared, "Correct solution");
                           DiffContentFactory factory = DiffContentFactory.getInstance();
                           DiffContent userSolutionContent = factory.create(currentProject, userDummyFiles);
                           DiffContent correctSolutionContent = factory.create(currentProject, correctSolutionDummyFile);
                           DiffRequest diffRequest = new SimpleDiffRequest(
                              "Compare User and Correct Solution", userSolutionContent, correctSolutionContent, "User solution", "Correct solution"
                           );
                           diffRequest.putUserData(DiffUserDataKeys.CONTEXT_ACTIONS, List.copyOf(InsertSolutionAction.forDiff(currentProject, currentTask, correctSolutionDummyFile)));
                           DiffManager.getInstance().showDiff(currentProject, diffRequest);
                           this.LOG.log(Level.INFO, String.format("DiffManager for task %s shown (file protocol v2).", currentTask.getKey()));
                        } catch (Exception e) {
                           this.LOG.log(Level.SEVERE, "Error while creating DiffRequest content for task " + currentTask.getKey(), e);
                        }
                     }
                  ),
               PluginUnload.EXPIRED
            );
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while creating DiffRequest content for task " + currentTask.getKey(), e);
         this.showFailure(localizer, currentTask);
      }
   }

   private VirtualFile userFilesToDummyVirtualFileV2(VirtualFile userFile, Set<String> skip) throws IOException {
      VirtualFile result = DummyFileSystem.getInstance().createRoot("User Solution");
      VfsUtil.copyDirectory(
         null,
         userFile,
         result,
         virtualFile -> !TaskFilesVisibility.shouldShow(virtualFile.getName(), virtualFile.isDirectory())
            ? false
            : SolutionView.copiesFromUser(
               virtualFile.isDirectory() ? null : VfsUtilCore.getRelativePath(virtualFile, userFile),
               virtualFile.isDirectory(),
               virtualFile.isDirectory() ? 0L : virtualFile.getLength(),
               skip
            )
      );
      return result;
   }

   private static VirtualFile preparedToDummyVirtualFile(SolutionView.Prepared prepared, String root) throws IOException {
      DummyFileSystem fileSystem = DummyFileSystem.getInstance();
      VirtualFile result = fileSystem.createRoot(root);

      for (SolutionView.Shown shown : prepared.files()) {
         String[] parts = shown.relativePath().split("/");
         VirtualFile parent = result;

         for (int i = 0; i < parts.length - 1; i++) {
            VirtualFile existing = parent.findChild(parts[i]);
            parent = existing != null ? existing : fileSystem.createChildDirectory(null, parent, parts[i]);
         }

         VirtualFile created = fileSystem.createChildFile(null, parent, parts[parts.length - 1]);
         created.setCharset(StandardCharsets.UTF_8);
         created.setBinaryContent(shown.content());
      }

      return result;
   }

   private void showFailure(LocalizationService localizer, Task task) {
      PluginNotifications.warn(
         localizer.getString("window.error.title"), String.format(localizer.getString("task.solution.failed"), HtmlSafeText.escape(task.getTitle()))
      );
   }

   private VirtualFile userFilesToDummyVirtualFile(VirtualFile userFile) throws IOException {
      VirtualFile result = DummyFileSystem.getInstance().createRoot("User Solution");
      VfsUtil.copyDirectory(
         null,
         userFile,
         result,
         virtualFile -> TaskFilesVisibility.shouldShow(virtualFile.getName(), virtualFile.isDirectory()) && !virtualFile.getName().endsWith(".jpg")
      );
      return result;
   }

   public VirtualFile templateToDummyVirtualFile(TaskTemplateInfo taskTemplateInfo, String root, String taskKey) throws IOException {
      taskKey = PartKey.withoutSuffix(taskKey);
      DummyFileSystem fileSystem = DummyFileSystem.getInstance();
      VirtualFile result = fileSystem.createRoot(root);

      for (TaskFileInfo taskFileInfo : taskTemplateInfo.files) {
         PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
         String pathToParse = taskFileInfo.path;
         if (settings.getProfessionOrUnknown() == ProfessionInfo.JAVA_MARATHON) {
            pathToParse = pathToParse.replace("marathon/halloweenbot/", "");
         }

         String[] splitedPath = pathToParse.replace(taskKey.replaceAll("\\.", "/") + "/", "").split("/");
         VirtualFile parent = result;

         for (int i = 0; i < splitedPath.length; i++) {
            if (splitedPath.length - 1 == i) {
               VirtualFile createdFile = fileSystem.createChildFile(null, parent, splitedPath[i]);
               Charset utf8 = StandardCharsets.UTF_8;
               createdFile.setCharset(utf8);
               Base64 base64 = new Base64();
               createdFile.setBinaryContent(base64.decode(taskFileInfo.content));
            } else {
               parent = fileSystem.createChildDirectory(null, parent, splitedPath[i]);
            }
         }
      }

      return result;
   }
}
