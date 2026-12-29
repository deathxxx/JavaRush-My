package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.toolwindow.filestree.TaskFilesVisibility;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.intellij.icons.AllIcons.Actions;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileTypes.FileTypeRegistry;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;

/** Diff toolbar button: appends every text file of the shown solution to the matching task file. */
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
         VirtualFile taskRoot = files.getTaskFilesRootVirtualFile(this.task);
         if (taskRoot == null || !taskRoot.isValid()) {
            PluginNotifications.warn(title, localized("solution.insert.no.file"));
            return;
         }

         List<String> skipped = new ArrayList<>();
         Map<String, String> solution = new LinkedHashMap<>();
         this.collectSolution(files, this.solutionRoot, "", solution, skipped);
         Set<String> existing = new LinkedHashSet<>();
         collectExisting(taskRoot, "", existing);
         VirtualFile entry = files.getEntryPointFile(this.task);
         String entryPath = entry == null || !"py".equalsIgnoreCase(entry.getExtension()) ? null : VfsUtilCore.getRelativePath(entry, taskRoot);
         Map<Document, String> additions = new LinkedHashMap<>();
         Map<String, String> created = new LinkedHashMap<>();
         List<String> done = new ArrayList<>();
         boolean already = false;

         for (Map.Entry<String, String> pair : SolutionAppend.targets(solution.keySet(), existing, entryPath, taskRoot.getName()).entrySet()) {
            String code = solution.get(pair.getKey());
            String target = pair.getValue();
            if (target == null) {
               skipped.add(pair.getKey());
               continue;
            }

            VirtualFile file = taskRoot.findFileByRelativePath(target);
            if (file == null) {
               created.put(target, SolutionAppend.normalize(code));
               done.add(target);
               continue;
            }

            Document document = file.isDirectory() ? null : FileDocumentManager.getInstance().getDocument(file);
            if (document == null) {
               skipped.add(target);
               continue;
            }

            String addition = SolutionAppend.addition(SEPARATOR, document.getText(), code);
            if (addition == null) {
               already = true;
            } else {
               additions.put(document, addition);
               done.add(target);
            }
         }

         if (!done.isEmpty()) {
            WriteCommandAction.writeCommandAction(this.project).withName(title).run(() -> {
               for (Map.Entry<String, String> file : created.entrySet()) {
                  int slash = file.getKey().lastIndexOf('/');
                  VirtualFile folder = slash < 0 ? taskRoot : VfsUtil.createDirectoryIfMissing(taskRoot, file.getKey().substring(0, slash));
                  VirtualFile child = folder.createChildData(this, file.getKey().substring(slash + 1));
                  child.setCharset(StandardCharsets.UTF_8);
                  child.setBinaryContent(file.getValue().getBytes(StandardCharsets.UTF_8));
               }

               additions.forEach((document, text) -> document.insertString(document.getTextLength(), text));
            });
            additions.keySet().forEach(FileDocumentManager.getInstance()::saveDocument);
            ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).repaintTaskFileTree();
         }

         String note = skipped.isEmpty() ? "" : localized("solution.insert.skipped") + " " + String.join(", ", skipped);
         if (!done.isEmpty()) {
            PluginNotifications.inform(localized("solution.insert.done"), String.join(", ", done) + (note.isEmpty() ? "" : ". " + note));
         } else if (already) {
            PluginNotifications.inform(title, localized("solution.insert.already") + (note.isEmpty() ? "" : " " + note));
         } else {
            PluginNotifications.warn(title, localized("solution.insert.no.code") + (note.isEmpty() ? "" : " " + note));
         }
      } catch (IOException | RuntimeException failure) {
         Failures.logUnlessCancelled(LOG, "Cannot insert the correct solution of " + this.task.getKey(), failure);
         PluginNotifications.warn(title, localized("solution.insert.failed"));
      }
   }

   @Override
   public @NotNull ActionUpdateThread getActionUpdateThread() {
      return ActionUpdateThread.BGT;
   }

   private void collectSolution(TaskFilesService files, VirtualFile folder, String prefix, Map<String, String> solution, List<String> skipped)
      throws IOException {
      for (VirtualFile child : folder.getChildren()) {
         String path = prefix + child.getName();
         if (child.isDirectory()) {
            this.collectSolution(files, child, path + "/", solution, skipped);
            continue;
         }

         byte[] bytes = child.contentsToByteArray();
         String text = new String(bytes, StandardCharsets.UTF_8);
         boolean binary = files.isBinaryFile(Path.of(child.getName()))
            || FileTypeRegistry.getInstance().getFileTypeByFileName(child.getName()).isBinary()
            || text.indexOf('\0') >= 0;
         if (binary || isStub(text)) {
            skipped.add(path);
         } else if (!text.isBlank()) {
            solution.put(path, text);
         }
      }
   }

   /** The diff shows a message instead of the content for linked and damaged files. */
   private static boolean isStub(String text) {
      String[] link = localized("file.protocol.solution.link").split("%s", 2);
      return text.equals(localized("file.protocol.solution.bad"))
         || link.length == 2 && text.length() < 1000 && text.startsWith(link[0]) && text.endsWith(link[1]);
   }

   private static void collectExisting(VirtualFile folder, String prefix, Set<String> paths) {
      for (VirtualFile child : folder.getChildren()) {
         if (TaskFilesVisibility.shouldShow(child.getName(), child.isDirectory())) {
            if (child.isDirectory()) {
               collectExisting(child, prefix + child.getName() + "/", paths);
            } else {
               paths.add(prefix + child.getName());
            }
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
