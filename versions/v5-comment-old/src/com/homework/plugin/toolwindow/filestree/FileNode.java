package com.homework.plugin.toolwindow.filestree;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.util.IconUtil;
import javax.swing.Icon;
import javax.swing.tree.DefaultMutableTreeNode;

public class FileNode extends DefaultMutableTreeNode {
   private VirtualFile virtualFile;
   private Icon icon;

   public FileNode(VirtualFile virtualFile, Project project) {
      this.virtualFile = virtualFile;
      this.setUserObject(virtualFile.getName());
      this.icon = IconUtil.getIcon(virtualFile, 1, project);
   }

   public VirtualFile getVirtualFile() {
      return this.virtualFile;
   }

   public void setVirtualFile(VirtualFile virtualFile) {
      this.virtualFile = virtualFile;
   }

   public Icon getIcon() {
      return this.icon;
   }
}
