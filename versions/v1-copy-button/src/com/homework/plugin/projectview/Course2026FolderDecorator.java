package com.homework.plugin.projectview;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.task.Course2026Folders;
import com.intellij.ide.projectView.PresentationData;
import com.intellij.ide.projectView.ProjectViewNode;
import com.intellij.ide.projectView.ProjectViewNodeDecorator;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

public final class Course2026FolderDecorator implements ProjectViewNodeDecorator {
   public void decorate(@NotNull ProjectViewNode<?> node, @NotNull PresentationData data) {
      Course2026Folders.Snapshot snapshot = Course2026Folders.current();
      if (snapshot != null) {
         VirtualFile file = node.getVirtualFile();
         if (file != null && file.isDirectory()) {
            Course2026Folders.Label label = Course2026Folders.labelFor(snapshot, file.getPath(), data.getPresentableText());
            if (label != null) {
               LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
               data.setLocationString(
                  Course2026Folders.joined(data.getLocationString(), Course2026Folders.listText(label, localizer.getString("project.view.level")))
               );
               String tooltip = Course2026Folders.tooltipText(label, localizer.getString("project.view.level.tooltip"));
               if (tooltip != null) {
                  data.setTooltip(Course2026Folders.joined(data.getTooltip(), tooltip));
               }
            }
         }
      }
   }
}
