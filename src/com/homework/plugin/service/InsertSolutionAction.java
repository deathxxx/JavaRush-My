package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.intellij.icons.AllIcons.Actions;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;

/** Diff toolbar button: appends the shown correct solution to the end of the task's .py file. */
public class InsertSolutionAction extends DumbAwareAction {
   static final String SEPARATOR = "#_____________________________";
   private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final Project project;
   private final Task task;
   private final VirtualFile solutionRoot;

   public InsertSolutionAction(Project project, Task task, VirtualFile solutionRoot) {
      super(localized("solution.insert"), null, Actions.MoveDown);
      this.project = project;
      this.task = task;
      this.solutionRoot = solutionRoot;
   }

   @Override
   public void actionPerformed(@NotNull AnActionEvent e) {
      String title = localized("solution.insert");

      try {
         TaskFilesService files = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
            .getService(TaskFilesService.class);
         VirtualFile target = files.getEntryPointFile(this.task);
         Document document = target != null && target.isValid() && "py".equalsIgnoreCase(target.getExtension())
            ? FileDocumentManager.getInstance().getDocument(target)
            : null;
         if (document == null) {
            PluginNotifications.warn(title, localized("solution.insert.no.file"));
            return;
         }

         VirtualFile taskRoot = files.getTaskFilesRootVirtualFile(this.task);
         String relative = taskRoot == null ? null : VfsUtilCore.getRelativePath(target, taskRoot);
         Map<String, String> solutions = new LinkedHashMap<>();
         collect(this.solutionRoot, "", solutions);
         String code = SolutionAppend.choose(solutions, relative == null ? target.getName() : relative);
         if (code == null || code.isBlank()) {
            PluginNotifications.warn(title, localized("solution.insert.no.code"));
            return;
         }

         String block = SolutionAppend.block(SEPARATOR, code);
         if (document.getText().stripTrailing().endsWith(block.strip())) {
            PluginNotifications.inform(title, localized("solution.insert.already"));
            return;
         }

         WriteCommandAction.runWriteCommandAction(this.project, title, null, () -> document.insertString(document.getTextLength(), block));
         FileDocumentManager.getInstance().saveDocument(document);
         PluginNotifications.inform(localized("solution.insert.done"), target.getName());
      } catch (IOException | RuntimeException failure) {
         Failures.logUnlessCancelled(LOG, "Cannot insert the correct solution of " + this.task.getKey(), failure);
         PluginNotifications.warn(title, localized("solution.insert.failed"));
      }
   }

   @Override
   public @NotNull ActionUpdateThread getActionUpdateThread() {
      return ActionUpdateThread.BGT;
   }

   private static void collect(VirtualFile folder, String prefix, Map<String, String> solutions) throws IOException {
      for (VirtualFile child : folder.getChildren()) {
         if (child.isDirectory()) {
            collect(child, prefix + child.getName() + "/", solutions);
         } else if (child.getName().endsWith(".py")) {
            solutions.put(prefix + child.getName(), new String(child.contentsToByteArray(), StandardCharsets.UTF_8));
         }
      }
   }

   static List<InsertSolutionAction> forDiff(Project project, Task task, VirtualFile solutionRoot) {
      return List.of(new InsertSolutionAction(project, task, solutionRoot));
   }

   private static String localized(String key) {
      return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString(key);
   }
}
