package com.homework.plugin.service.lang;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;

public interface TaskTerminal {
   String OPEN_TEXT_KEY = "terminal.open.task.folder";

   static TaskTerminal get() {
      return (TaskTerminal)ApplicationManager.getApplication().getService(TaskTerminal.class);
   }

   void openInTaskFolder(Project var1, String var2);
}
