package com.homework.plugin.toolwindow.filestree;

import com.intellij.icons.AllIcons.Nodes;
import com.intellij.ui.SimpleColoredComponent;
import java.awt.Component;
import javax.swing.JTree;
import javax.swing.tree.TreeCellRenderer;

public class TaskFileCellRenderer implements TreeCellRenderer {
   @Override
   public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded, boolean leaf, int row, boolean hasFocus) {
      if (value instanceof FileNode fileNode) {
         SimpleColoredComponent component = new SimpleColoredComponent();
         component.setIcon(fileNode.getIcon());
         component.append(fileNode.getUserObject().toString());
         return component;
      } else if (value instanceof DirectoryNode fileNode) {
         SimpleColoredComponent component = new SimpleColoredComponent();
         component.setIcon(Nodes.Package);
         component.append(fileNode.getUserObject().toString());
         return component;
      } else {
         return null;
      }
   }
}
