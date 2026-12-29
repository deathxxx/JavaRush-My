package com.homework.plugin.toolwindow;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.task.Task;
import com.intellij.icons.AllIcons.Actions;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.DumbAwareAction;
import java.awt.datatransfer.StringSelection;
import java.util.function.Supplier;
import org.jetbrains.annotations.NotNull;

public class CopyConditionAction extends DumbAwareAction {
   private final Supplier<Task> shownTask;

   public CopyConditionAction(Supplier<Task> shownTask) {
      super(localized("condition.copy"), null, Actions.Copy);
      this.shownTask = shownTask;
   }

   @Override
   public void actionPerformed(@NotNull AnActionEvent e) {
      Task task = this.shownTask.get();
      if (ConditionText.isAvailable(task)) {
         CopyPasteManager.getInstance().setContents(new StringSelection(ConditionText.of(task, localized("task.requirements"))));
      }
   }

   @Override
   public void update(@NotNull AnActionEvent e) {
      e.getPresentation().setText(localized("condition.copy"));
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
