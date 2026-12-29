package com.homework.plugin.visualtree;

public final class PageFinish {
   private PageFinish() {
   }

   public static void run(PageFinish.Steps steps) {
      int arrived = steps.fill();
      steps.labelLoaded();
      steps.logLoaded();
      EmptyLevelPrune.Result pruned = steps.prune();
      boolean verdictChanged = steps.questVerdictChanged();
      if (EmptyLevelPrune.refreshAfter(verdictChanged, pruned)) {
         steps.refreshTree();
      }

      if (verdictChanged) {
         steps.reconsiderAutoExpansion();
      }

      if (pruned != EmptyLevelPrune.Result.KEPT) {
         steps.logHidden(arrived);
      }
   }

   public interface Steps {
      int fill();

      void labelLoaded();

      void logLoaded();

      EmptyLevelPrune.Result prune();

      boolean questVerdictChanged();

      void refreshTree();

      void reconsiderAutoExpansion();

      void logHidden(int var1);
   }
}
