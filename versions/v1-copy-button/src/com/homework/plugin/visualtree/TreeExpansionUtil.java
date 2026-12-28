package com.homework.plugin.visualtree;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JTree;
import javax.swing.tree.TreePath;

public class TreeExpansionUtil {
   private final JTree tree;
   private final List<TreePath> treeState = new ArrayList<>();

   public TreeExpansionUtil(JTree tree) {
      this.tree = tree;
   }

   public String getExpansionState() {
      return this.getExpansionState(null);
   }

   public String getExpansionState(TreePath skip) {
      List<List<String>> paths = new ArrayList<>();

      for (int i = 0; i < this.tree.getRowCount(); i++) {
         if (this.tree.isExpanded(i)) {
            TreePath path = this.tree.getPathForRow(i);
            if ((skip == null || !skip.equals(path)) && path != null && path.getPathCount() > 1) {
               List<String> names = new ArrayList<>();
               Object[] nodes = path.getPath();

               for (int n = 1; n < nodes.length; n++) {
                  names.add(String.valueOf(nodes[n]));
               }

               paths.add(names);
            }
         }
      }

      return TreeExpansionState.encode(paths);
   }

   public void setExpansionState(String s) {
      for (List<String> names : TreeExpansionState.decode(s)) {
         TreePath path = this.pathByNames(names);
         if (path != null) {
            this.tree.expandPath(path);
         }
      }
   }

   private TreePath pathByNames(List<String> names) {
      Object root = this.tree.getModel().getRoot();
      if (root == null) {
         return null;
      }

      TreePath path = new TreePath(root);
      Object current = root;

      for (String name : names) {
         Object child = this.childByName(current, name);
         if (child == null) {
            return null;
         }

         path = path.pathByAddingChild(child);
         current = child;
      }

      return path;
   }

   private Object childByName(Object parent, String name) {
      int count = this.tree.getModel().getChildCount(parent);

      for (int i = 0; i < count; i++) {
         Object child = this.tree.getModel().getChild(parent, i);
         if (name.equals(String.valueOf(child))) {
            return child;
         }
      }

      return null;
   }

   public void freezeExpansionState() {
      this.treeState.clear();

      for (int i = 0; i < this.tree.getRowCount(); i++) {
         if (this.tree.isExpanded(i)) {
            this.treeState.add(this.tree.getPathForRow(i));
         }
      }
   }

   public void unfreezeExpansionState() {
      for (TreePath treePath : this.treeState) {
         TreePath current = this.inCurrentModel(treePath);
         if (current != null) {
            this.tree.expandPath(current);
         }
      }
   }

   private TreePath inCurrentModel(TreePath old) {
      Object root = this.tree.getModel().getRoot();
      if (root != null && old != null && root.equals(old.getPathComponent(0))) {
         TreePath path = new TreePath(root);
         Object current = root;

         for (int i = 1; i < old.getPathCount(); i++) {
            Object wanted = old.getPathComponent(i);
            Object found = null;
            int count = this.tree.getModel().getChildCount(current);

            for (int c = 0; c < count; c++) {
               Object child = this.tree.getModel().getChild(current, c);
               if (child.equals(wanted)) {
                  found = child;
                  break;
               }
            }

            if (found == null) {
               return null;
            }

            path = path.pathByAddingChild(found);
            current = found;
         }

         return path;
      } else {
         return null;
      }
   }
}
