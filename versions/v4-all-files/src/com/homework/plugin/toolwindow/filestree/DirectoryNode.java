package com.homework.plugin.toolwindow.filestree;

import com.homework.plugin.log.PluginLog;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.lang.TaskFilesService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import javax.swing.tree.DefaultMutableTreeNode;

public class DirectoryNode extends DefaultMutableTreeNode {
   private PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private VirtualFile virtualFile;
   private boolean isRootPackage;
   private Project currentProject;

   public DirectoryNode(VirtualFile virtualFile, boolean isRootPackage, Project currentProject) {
      this.virtualFile = virtualFile;
      this.isRootPackage = isRootPackage;
      this.currentProject = currentProject;
      String[] packageName = new String[]{virtualFile.getName()};
      if (isRootPackage) {
         packageName[0] = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
            .getService(TaskFilesService.class)
            .getPackageNameForTreeView(virtualFile);
      }

      this.setUserObject(packageName[0]);
      this.rebuildChildren();
   }

   public VirtualFile getVirtualFile() {
      return this.virtualFile;
   }

   public void setVirtualFile(VirtualFile virtualFile) {
      this.virtualFile = virtualFile;
   }

   public void rebuildChildren() {
      this.removeAllChildren();
      if (this.virtualFile.isValid()) {
         for (VirtualFile child : this.virtualFile.getChildren()) {
            if (TaskFilesVisibility.shouldShow(child.getName(), child.isDirectory())) {
               if (child.isDirectory()) {
                  this.add(new DirectoryNode(child, false, this.currentProject));
               } else {
                  try {
                     this.add(new FileNode(child, this.currentProject));
                  } catch (Throwable t) {
                     PluginLog.severe("Cannot add file node for " + child, t);
                  }
               }
            }
         }
      }
   }

   public boolean isRootPackage() {
      return this.isRootPackage;
   }
}
