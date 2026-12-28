package com.homework.plugin.pro;

import com.intellij.openapi.actionSystem.AnAction;

public abstract class PluginAction extends AnAction {
   protected final void outliveClosedProjects() {
      this.getTemplatePresentation().setApplicationScope(true);
   }
}
