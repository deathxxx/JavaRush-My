package com.homework.plugin.visualtree;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.MutableTreeNode;

public final class LevelFill {
   private LevelFill() {
   }

   public static <T> int fill(DefaultMutableTreeNode level, List<T> tasks, Predicate<T> shown, Function<T, MutableTreeNode> card) {
      level.removeAllChildren();

      for (T task : tasks) {
         if (shown.test(task)) {
            level.add(card.apply(task));
         }
      }

      return tasks.size();
   }
}
