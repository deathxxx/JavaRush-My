package com.homework.plugin.task;

import com.homework.plugin.client.TaskByKeyAnswer;
import com.homework.plugin.client.dto.TaskInfo;
import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Course2026Continue {
   static final Comparator<String> COURSE_ORDER = Comparator.comparingInt(Course2026Continue::courseLevel).thenComparing(Comparator.naturalOrder());

   private Course2026Continue() {
   }

   public static NextTask.Choice choose(TaskTree tree, CourseStatusIndex index) {
      return choose(tree, index, Set.of());
   }

   public static NextTask.Choice choose(TaskTree tree, CourseStatusIndex index, Set<String> unplaceable) {
      if (!TreeNodeVisibility.questsWithoutGames(tree).isEmpty() && index != null && !index.isEmpty()) {
         for (String key : index.knownKeys()) {
            if (!TaskKey.isCourse2026(key)) {
               return null;
            }
         }

         String bestKey = null;
         Task bestTask = null;
         int bestRank = Integer.MAX_VALUE;
         Set<String> decidedByTree = new HashSet<>();

         for (Quest quest : TreeNodeVisibility.questsWithoutGames(tree)) {
            for (Level level : TreeNodeVisibility.levelsOf(quest)) {
               for (Task task : TreeNodeVisibility.tasksOf(level)) {
                  if (task != null && task.getKey() != null) {
                     if (!TaskKey.isCourse2026(task.getKey())) {
                        return null;
                     }

                     decidedByTree.add(task.getKey());
                     TaskStatus status = task.getTaskStatus() != null ? task.getTaskStatus() : index.statusOf(task.getKey());
                     int rank = rankOf(status);
                     if (rank >= 0 && precedes(rank, task.getKey(), bestRank, bestKey)) {
                        bestRank = rank;
                        bestKey = task.getKey();
                        bestTask = task;
                     }
                  }
               }
            }
         }

         for (String key : index.knownKeys()) {
            if (!decidedByTree.contains(key) && (unplaceable == null || !unplaceable.contains(key))) {
               int rank = rankOf(index.statusOf(key));
               if (rank >= 0 && precedes(rank, key, bestRank, bestKey)) {
                  bestRank = rank;
                  bestKey = key;
                  bestTask = null;
               }
            }
         }

         if (bestKey == null) {
            return null;
         } else {
            return bestTask != null ? new NextTask.Open(bestTask) : new NextTask.ByKey(bestKey);
         }
      } else {
         return null;
      }
   }

   public static Course2026Continue.AfterKey afterAnswer(
      TaskByKeyAnswer answer, String key, TaskTree tree, int requestsLeft, boolean stillWanted, NextTask.Chain chain
   ) {
      NextTask.Chain byKey = chain.wentByKey();
      if (!stillWanted) {
         return new Course2026Continue.Drop();
      }

      int left = requestsLeft - 1;
      if (answer != null && answer.kind() != TaskByKeyAnswer.Kind.NO_ANSWER) {
         if (answer.kind() != TaskByKeyAnswer.Kind.FOUND) {
            return new Course2026Continue.GiveUp("the server does not know the task", true);
         }

         TaskInfo info = answer.task();
         if (!SharedTaskLookup.belongsToTree(info, key, tree)) {
            return new Course2026Continue.GiveUp("the answer is another task or lies outside the quests of this tree", true);
         }

         for (Quest quest : TreeNodeVisibility.questsWithoutGames(tree)) {
            if (info.questServerKey.equals(quest.questKeyForServer())) {
               for (Level level : TreeNodeVisibility.levelsOf(quest)) {
                  if (level != null && level.getIdentifier() != null && level.getIdentifier().equals(info.level)) {
                     if (!TreeNodeVisibility.tasksLoaded(level)) {
                        return left > 0
                           ? new Course2026Continue.LoadLevel(quest, level, left - 1, byKey)
                           : new Course2026Continue.GiveUp("no requests left for its level " + info.questServerKey + "#" + info.level, false);
                     }

                     for (Task task : TreeNodeVisibility.tasksOf(level)) {
                        if (task != null && key.equals(task.getKey())) {
                           return new Course2026Continue.AskAgain(left, byKey);
                        }
                     }

                     return new Course2026Continue.GiveUp("its level " + info.questServerKey + "#" + info.level + " is loaded without it", true);
                  }
               }

               return new Course2026Continue.GiveUp("the quest " + info.questServerKey + " has no level " + info.level, true);
            }
         }

         return new Course2026Continue.GiveUp("its quest " + info.questServerKey + " is not in the tree", true);
      } else {
         return new Course2026Continue.GiveUp("no answer from the server", false);
      }
   }

   private static int rankOf(TaskStatus status) {
      if (status == TaskStatus.IN_PROGRESS) {
         return 0;
      } else {
         return status != TaskStatus.ASSIGNED && status != TaskStatus.ASSIGNED_HIDDEN ? -1 : 1;
      }
   }

   private static boolean precedes(int rank, String key, int bestRank, String bestKey) {
      if (bestKey == null) {
         return true;
      } else {
         return rank != bestRank ? rank < bestRank : COURSE_ORDER.compare(key, bestKey) < 0;
      }
   }

   private static int courseLevel(String key) {
      return TaskKey.levelOf(key).orElse(Integer.MAX_VALUE);
   }

   public sealed interface AfterKey permits Course2026Continue.LoadLevel, Course2026Continue.AskAgain, Course2026Continue.GiveUp, Course2026Continue.Drop {
   }

   public record AskAgain(int requestsLeft, NextTask.Chain chain) implements Course2026Continue.AfterKey {
   }

   public record Drop() implements Course2026Continue.AfterKey {
   }

   public record GiveUp(String why, boolean unplaceable) implements Course2026Continue.AfterKey {
   }

   public record LoadLevel(Quest quest, Level level, int requestsLeft, NextTask.Chain chain) implements Course2026Continue.AfterKey {
   }

   public static final class Unplaceable {
      private final Set<String> keys = new HashSet<>();
      private long session;
      private Reference<TaskTree> tree = new WeakReference<>(null);
      private List<String> quests = List.of();

      public NextTask.Choice continueCourse(TaskTree tree, CourseStatusIndex index, long session) {
         return NextTask.continueCourse(tree, index, this.current(session, tree));
      }

      synchronized Set<String> current(long session, TaskTree tree) {
         this.forgetIfStale(session, tree);
         return Set.copyOf(this.keys);
      }

      public synchronized void remember(String key, long session, TaskTree tree) {
         this.forgetIfStale(session, tree);
         if (key != null) {
            this.keys.add(key);
         }
      }

      private void forgetIfStale(long session, TaskTree tree) {
         List<String> questKeys = serverQuestKeysOf(tree);
         if (session != this.session || this.tree.get() != tree || !questKeys.equals(this.quests)) {
            this.keys.clear();
            this.session = session;
            this.tree = new WeakReference<>(tree);
            this.quests = questKeys;
         }
      }

      private static List<String> serverQuestKeysOf(TaskTree tree) {
         List<String> out = new ArrayList<>();

         for (Quest quest : TreeNodeVisibility.questsWithoutGames(tree)) {
            out.add(quest.questKeyForServer());
         }

         return out;
      }
   }
}
