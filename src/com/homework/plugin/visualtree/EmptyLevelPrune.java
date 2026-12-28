package com.homework.plugin.visualtree;

import com.homework.plugin.task.TreeNodeVisibility;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;

public final class EmptyLevelPrune {
   private EmptyLevelPrune() {
   }

   public static boolean refreshAfter(boolean questVerdictChanged, EmptyLevelPrune.Result pruned) {
      return questVerdictChanged || pruned == EmptyLevelPrune.Result.QUEST_EMPTIED;
   }

   public static EmptyLevelPrune.Result apply(DefaultTreeModel model, DefaultMutableTreeNode level) {
      if (level != null && !TreeNodeVisibility.showLevelNode(true, level.getChildCount(), false, false)) {
         if (level.getParent() instanceof DefaultMutableTreeNode quest) {
            model.removeNodeFromParent(level);
            return quest.getChildCount() == 0 ? EmptyLevelPrune.Result.QUEST_EMPTIED : EmptyLevelPrune.Result.REMOVED;
         } else {
            return EmptyLevelPrune.Result.KEPT;
         }
      } else {
         return EmptyLevelPrune.Result.KEPT;
      }
   }

   public enum Result {
      KEPT,
      REMOVED,
      QUEST_EMPTIED;
   }
}
