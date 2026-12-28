package com.homework.plugin.task;

import com.homework.plugin.client.TaskByKeyAnswer;
import com.homework.plugin.client.dto.TaskInfo;
import java.util.List;
import java.util.OptionalInt;

public final class SharedTaskLookup {
   private SharedTaskLookup() {
   }

   public static boolean shouldRequest(boolean lazyModeEnabled, String taskKey, boolean alreadyOpen, boolean foundInTree) {
      return lazyModeEnabled && taskKey != null && !taskKey.isBlank() && !alreadyOpen && !foundInTree;
   }

   public static OptionalInt levelToRequest(String taskKey) {
      return TaskKey.levelOf(taskKey);
   }

   public static Task pick(List<TaskInfo> fromServer, String taskKey) {
      TaskInfo info = pickInfo(fromServer, taskKey);
      return info == null ? null : TaskTree.taskInfoToTask(info);
   }

   public static TaskInfo pickInfo(List<TaskInfo> fromServer, String taskKey) {
      if (fromServer != null && taskKey != null) {
         for (TaskInfo candidate : fromServer) {
            if (candidate != null && taskKey.equals(candidate.key)) {
               return candidate;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static SharedTaskLookup.LevelToAttach levelToAttach(TaskInfo info) {
      return info != null && info.questServerKey != null && !info.questServerKey.isBlank() && info.level != null
         ? new SharedTaskLookup.LevelToAttach(info.questServerKey, info.level)
         : null;
   }

   public static boolean asksByKeyAfterMiss(String taskKey) {
      return TaskKey.isCourse2026(taskKey);
   }

   public static boolean studentOpenedAnother(String currentKey, boolean currentShown, String chosenKey) {
      return currentKey != null && (currentShown || !currentKey.equals(chosenKey));
   }

   public static SharedTaskLookup.ByKey judgeByKey(TaskByKeyAnswer answer, String requestedKey, TaskTree tree) {
      if (answer == null || answer.kind() == TaskByKeyAnswer.Kind.NO_ANSWER) {
         return SharedTaskLookup.ByKey.KEEP_KEY;
      } else if (answer.kind() == TaskByKeyAnswer.Kind.FOUND && TreeNodeVisibility.questsOf(tree).isEmpty()) {
         return SharedTaskLookup.ByKey.KEEP_KEY;
      } else {
         return belongsToTree(answer.task(), requestedKey, tree) ? SharedTaskLookup.ByKey.OPEN : SharedTaskLookup.ByKey.SPEND_KEY;
      }
   }

   public static boolean belongsToTree(TaskInfo info, String requestedKey, TaskTree tree) {
      if (info != null
         && requestedKey != null
         && requestedKey.equals(info.key)
         && info.level != null
         && info.questServerKey != null
         && !info.questServerKey.isBlank()) {
         for (Quest quest : TreeNodeVisibility.questsOf(tree)) {
            if (quest != null && info.questServerKey.equals(quest.questKeyForServer())) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public enum ByKey {
      OPEN,
      SPEND_KEY,
      KEEP_KEY;
   }

   public record LevelToAttach(String questServerKey, int level) {
   }
}
