package com.homework.plugin.toolwindow;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.intellij.icons.AllIcons.Actions;
import com.intellij.icons.AllIcons.General;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;

/** Copies the condition and writes it next to the task's .py file as .md and .html. The .py file itself is never written. */
public class SaveConditionAction extends DumbAwareAction {
   private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final Supplier<Task> shownTask;

   public SaveConditionAction(Supplier<Task> shownTask) {
      super(localized("condition.save"), null, Actions.MenuSaveall);
      this.shownTask = shownTask;
   }

   @Override
   public void actionPerformed(@NotNull AnActionEvent e) {
      Task task = this.shownTask.get();
      if (!ConditionText.isAvailable(task)) {
         return;
      }

      String requirementsTitle = localized("task.requirements");
      CopyPasteManager.getInstance().setContents(new StringSelection(ConditionText.of(task, requirementsTitle)));

      try {
         VirtualFile taskFile = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
            .getService(TaskFilesService.class)
            .getEntryPointFile(task);
         if (taskFile == null || !taskFile.isValid() || taskFile.getParent() == null || !"py".equalsIgnoreCase(taskFile.getExtension())) {
            PluginNotifications.warn(localized("condition"), localized("condition.save.no.file"));
            return;
         }

         VirtualFile folder = taskFile.getParent();
         String baseName = taskFile.getNameWithoutExtension();
         Map<String, byte[]> files = new LinkedHashMap<>();
         files.put(baseName + ".md", ConditionText.markdown(task, requirementsTitle).getBytes(StandardCharsets.UTF_8));
         files.put(baseName + ".html", ConditionText.html(task, requirementsTitle).getBytes(StandardCharsets.UTF_8));
         String names = String.join(", ", files.keySet());
         StringBuilder different = new StringBuilder();

         for (Map.Entry<String, byte[]> entry : files.entrySet()) {
            VirtualFile existing = folder.findChild(entry.getKey());
            if (existing != null && !Arrays.equals(existing.contentsToByteArray(), entry.getValue())) {
               different.append('\n').append(entry.getKey());
            }
         }

         if (!different.isEmpty()
            && Messages.showYesNoDialog(
                  e.getProject(), localized("condition.save.overwrite") + different, localized("condition.save"), General.QuestionDialog
               )
               != Messages.YES) {
            return;
         }

         WriteAction.run(() -> {
            for (Map.Entry<String, byte[]> entry : files.entrySet()) {
               VirtualFile file = folder.findOrCreateChildData(this, entry.getKey());
               file.setCharset(StandardCharsets.UTF_8);
               file.setBinaryContent(entry.getValue());
            }
         });
         ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).repaintTaskFileTree();
         PluginNotifications.inform(localized("condition.save.done"), names);
      } catch (IOException | RuntimeException failure) {
         Failures.logUnlessCancelled(LOG, "Cannot save the condition of " + task.getKey(), failure);
         PluginNotifications.warn(localized("condition"), localized("condition.save.failed"));
      }
   }

   @Override
   public void update(@NotNull AnActionEvent e) {
      e.getPresentation().setText(localized("condition.save"));
      e.getPresentation().setEnabled(ConditionText.isAvailable(this.shownTask.get()));
   }

   @Override
   public @NotNull ActionUpdateThread getActionUpdateThread() {
      return ActionUpdateThread.EDT;
   }

   private static String localized(String key) {
      return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString(key);
   }
}
