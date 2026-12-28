package com.homework.plugin.visualtree;

import java.util.Objects;
import javax.swing.tree.DefaultMutableTreeNode;

public class MyTreeRoot extends DefaultMutableTreeNode {
   private String name;

   public MyTreeRoot(Object userObject, boolean allowsChildren, String name) {
      super(userObject, allowsChildren);
      this.name = name;
   }

   @Override
   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         MyTreeRoot that = (MyTreeRoot)o;
         return Objects.equals(this.name, that.name);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.name);
   }
}
