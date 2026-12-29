package com.homework.plugin.service;

import com.homework.plugin.service.lang.SolutionFileFilter;
import com.homework.plugin.task.OpenWorkbooks;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.ui.PluginNotifications;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.util.SystemInfo;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

final class OpenWorkbookWarning {
   static final String KEY = "workbook.open";

   private OpenWorkbookWarning() {
   }

   static void beforeSending(Task task, Path folder, Logger log) {
      try {
         if (!OpenWorkbooks.appliesTo(TaskProfileRows.forKey(task.getNormalizedKey())) || folder == null || !Files.isDirectory(folder)) {
            PluginNotifications.expire("workbook.open");
            return;
         }

         SolutionFileFilter.Profile set = SolutionFileFilter.profileFor(task.getNormalizedKey());
         LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         OpenWorkbooks.Balloon balloon = OpenWorkbooks.onValidate(
            folder, dir -> SolutionFileFilter.skipsDirectory(set, folder, dir), texts::getString, SystemInfo.isMac
         );
         if (balloon == null) {
            PluginNotifications.expire("workbook.open");
            return;
         }

         log.log(Level.INFO, "Validation of " + task.getKey() + ": " + balloon.books().size() + " workbook(s) open in Excel, the student is told");
         PluginNotifications.warnOnce("workbook.open", balloon.title(), balloon.text(), List.of());
      } catch (IOException failure) {
         log.log(Level.INFO, "Validation of " + task.getKey() + ": cannot look for workbooks open in Excel", failure);
      } catch (RuntimeException failure) {
         log.log(Level.WARNING, "Validation of " + task.getKey() + ": the open workbook check failed", failure);
      }
   }
}
