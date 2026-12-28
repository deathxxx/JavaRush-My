package com.homework.plugin.service.synchronizer;

import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.client.dto.user.ProfessionName;
import java.util.Objects;

public final class TaskSyncDecision {
   private TaskSyncDecision() {
   }

   public static TaskSyncDecision.Kind decide(String previousProfession, String currentProfession, boolean profileArrived, boolean treeHasTasks) {
      return decide(previousProfession, currentProfession, profileArrived, treeHasTasks, false);
   }

   public static TaskSyncDecision.Kind decide(
      String previousProfession, String currentProfession, boolean profileArrived, boolean treeHasTasks, boolean premiumChanged
   ) {
      return decide(previousProfession, currentProfession, profileArrived, treeHasTasks, premiumChanged, true);
   }

   public static TaskSyncDecision.Kind decide(
      String previousProfession, String currentProfession, boolean profileArrived, boolean treeHasTasks, boolean premiumChanged, boolean treeFitsMode
   ) {
      if (!profileArrived) {
         return TaskSyncDecision.Kind.NOTHING;
      } else if (!treeHasTasks) {
         return TaskSyncDecision.Kind.FULL_TREE;
      } else if (!Objects.equals(previousProfession, currentProfession)) {
         return TaskSyncDecision.Kind.COURSE_CHANGED;
      } else if (premiumChanged) {
         return TaskSyncDecision.Kind.FULL_TREE;
      } else {
         return !treeFitsMode ? TaskSyncDecision.Kind.FULL_TREE : TaskSyncDecision.Kind.STATUSES;
      }
   }

   public static TaskSyncDecision.Kind decide(MeProfile saved, MeProfile fresh, boolean treeHasTasks, boolean premiumChanged, boolean treeFitsMode) {
      return decide(ProfessionName.asSent(saved), ProfessionName.asSent(fresh), fresh != null, treeHasTasks, premiumChanged, treeFitsMode);
   }

   static void act(TaskSyncDecision.Kind kind, TaskSyncDecision.Requests requests) {
      switch (kind) {
         case FULL_TREE:
            requests.tree(false);
            break;
         case COURSE_CHANGED:
            requests.tree(true);
            break;
         case STATUSES:
            requests.statuses();
         case NOTHING:
      }
   }

   public enum Kind {
      FULL_TREE,
      COURSE_CHANGED,
      STATUSES,
      NOTHING;
   }

   interface Requests {
      void tree(boolean var1);

      void statuses();
   }
}
