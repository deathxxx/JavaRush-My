package com.homework.plugin.task;

import java.util.List;
import java.util.Set;

public final class NextTask {
   private NextTask() {
   }

   public static NextTask.Choice after(TaskTree tree, String currentKey) {
      return after(tree, currentKey, null);
   }

   public static NextTask.Choice after(TaskTree tree, String currentKey, CourseStatusIndex index) {
      return tree != null && currentKey != null && tree.getQuestList() != null ? walk(tree, currentKey, index) : new NextTask.Nothing(true);
   }

   public static NextTask.Choice first(TaskTree tree, CourseStatusIndex index) {
      return tree != null && tree.getQuestList() != null ? walk(tree, null, index) : new NextTask.Nothing(true);
   }

   private static NextTask.Choice walk(TaskTree tree, String currentKey, CourseStatusIndex index) {
      boolean fromStart = currentKey == null;
      boolean passed = fromStart;
      boolean startedInGames = false;
      boolean couldNotJudge = false;

      for (Quest quest : tree.getQuestList()) {
         if (quest != null) {
            boolean games = quest.getIdentifier() == Quest.QuestIdentifier.QUEST_GAMES;
            if (!games || !passed || startedInGames) {
               String prefix = index != null && !index.looksTruncated() ? TreeNodeVisibility.questPrefixOf(quest, tree, index) : null;

               for (Level level : TreeNodeVisibility.levelsOf(quest)) {
                  if (level != null) {
                     List<Task> tasks = TreeNodeVisibility.tasksOf(level);
                     if (passed && !TreeNodeVisibility.tasksLoaded(level)) {
                        if (prefix == null || level.getIdentifier() == null || !index.isLevelFullySolved(prefix, level.getIdentifier())) {
                           if (!fromStart || prefix != null) {
                              return new NextTask.LoadLevel(quest, level);
                           }

                           couldNotJudge = true;
                        }
                     } else {
                        for (Task task : tasks) {
                           if (task != null && task.getKey() != null) {
                              if (!passed) {
                                 if (task.getKey().equals(currentKey)) {
                                    passed = true;
                                    startedInGames = games;
                                 }
                              } else if (!isSolved(task.getTaskStatus())) {
                                 return isOpenable(task.getTaskStatus()) ? new NextTask.Open(task) : new NextTask.Locked(task);
                              }
                           } else if (passed) {
                              couldNotJudge = true;
                           }
                        }
                     }
                  } else if (passed) {
                     couldNotJudge = true;
                  }
               }
            }
         } else if (passed) {
            couldNotJudge = true;
         }
      }

      return new NextTask.Nothing(couldNotJudge);
   }

   public static boolean worthOffering(NextTask.Choice choice) {
      return !(choice instanceof NextTask.Nothing);
   }

   public static NextTask.Message messageFor(NextTask.Choice choice, String currentKey) {
      return choice instanceof NextTask.Nothing nothing && nothing.couldNotJudge()
         ? new NextTask.Message("task.next.failed.title", "task.continue.unknown")
         : new NextTask.Message("task.next.none.title", currentKey == null ? "task.continue.none" : "task.next.none");
   }

   private static boolean isSolved(TaskStatus status) {
      return status == TaskStatus.SOLVED || status == TaskStatus.SOLVED_FINAL;
   }

   private static boolean isOpenable(TaskStatus status) {
      return status == TaskStatus.ASSIGNED || status == TaskStatus.ASSIGNED_HIDDEN || status == TaskStatus.IN_PROGRESS;
   }

   public static NextTask.Choice continueCourse(TaskTree tree, CourseStatusIndex index) {
      return continueCourse(tree, index, Set.of());
   }

   public static NextTask.Choice continueCourse(TaskTree tree, CourseStatusIndex index, Set<String> unplaceable) {
      NextTask.Choice course2026 = Course2026Continue.choose(tree, index, unplaceable);
      return course2026 != null ? course2026 : first(tree, index);
   }

   public static boolean leaveToStudent(NextTask.Chain chain, NextTask.Current now) {
      if (chain != null && chain.viaKey() && now != null && now.key() != null && now.shown()) {
         NextTask.Current atClick = chain.atClick();
         return atClick == null || !atClick.shown() || !now.key().equals(atClick.key());
      } else {
         return false;
      }
   }

   public record ByKey(String key) implements NextTask.Choice {
   }

   public record Chain(String afterKey, NextTask.Current atClick, boolean viaKey, long ask) {
      public static NextTask.Chain nextAfter(String solvedKey) {
         return new NextTask.Chain(solvedKey, null, false, 0L);
      }

      public static NextTask.Chain askAfter(String key, long ask) {
         return new NextTask.Chain(key, null, false, ask);
      }

      public static NextTask.Chain continueFrom(NextTask.Current atClick) {
         return new NextTask.Chain(null, atClick, false, 0L);
      }

      public NextTask.Chain wentByKey() {
         return new NextTask.Chain(this.afterKey, this.atClick, true, this.ask);
      }

      public boolean asks() {
         return this.ask != 0L;
      }
   }

   public sealed interface Choice permits NextTask.Open, NextTask.Locked, NextTask.LoadLevel, NextTask.Nothing, NextTask.ByKey {
   }

   public record Current(String key, boolean shown) {
      public static final NextTask.Current NONE = new NextTask.Current(null, false);

      public static NextTask.Current of(Task current, boolean shown) {
         return new NextTask.Current(current == null ? null : current.getKey(), shown);
      }
   }

   public record LoadLevel(Quest quest, Level level) implements NextTask.Choice {
   }

   public record Locked(Task task) implements NextTask.Choice {
   }

   public record Message(String titleKey, String textKey) {
   }

   public record Nothing(boolean couldNotJudge) implements NextTask.Choice {
   }

   public record Open(Task task) implements NextTask.Choice {
   }
}
