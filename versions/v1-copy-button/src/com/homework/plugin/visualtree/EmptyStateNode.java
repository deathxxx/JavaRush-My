package com.homework.plugin.visualtree;

import javax.swing.tree.DefaultMutableTreeNode;

public class EmptyStateNode extends DefaultMutableTreeNode {
   private final String message;
   private final String hint;

   public EmptyStateNode(String message, String hint) {
      super(message);
      this.message = message;
      this.hint = hint;
   }

   public String getMessage() {
      return this.message;
   }

   public String getHint() {
      return this.hint;
   }
}
