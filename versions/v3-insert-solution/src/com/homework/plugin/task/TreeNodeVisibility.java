package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class TreeNodeVisibility {
   private TreeNodeVisibility() {
   }

   public static boolean showNode(boolean childrenLoaded, int visibleChildren) {
      return !childrenLoaded || visibleChildren > 0;
   }

   public static boolean showLevelNode(boolean tasksLoaded, int visibleChildren, boolean hiddenByCourseStatuses, boolean hiddenBySearch) {
      return tasksLoaded ? showNode(true, visibleChildren) : !hiddenByCourseStatuses && !hiddenBySearch;
   }

   public static String questPrefixOf(Quest quest) {
      return recogniseByTasks(quest).prefix();
   }

   static TreeNodeVisibility.Recognition recogniseByTasks(Quest quest) {
      String found = null;

      for (Level level : levelsOf(quest)) {
         for (Task task : tasksOf(level)) {
            if (task != null) {
               if (!LevelNumbering.keyAgreesWithLevel(task.getKey(), level.getIdentifier())) {
                  return TreeNodeVisibility.Recognition.LYING;
               }

               Optional<String> prefix = TaskKey.questPrefixOf(task.getKey());
               if (found == null && prefix.isPresent()) {
                  found = prefix.get();
               }
            }
         }
      }

      return found == null ? TreeNodeVisibility.Recognition.NOTHING_LOADED : new TreeNodeVisibility.Recognition(found, false);
   }

   public static String questPrefixOf(Quest quest, TaskTree taskTree, CourseStatusIndex index) {
      String byKeys = keyVerdict(quest, taskTree, index);
      return byKeys != null ? byKeys : ServerQuestMatch.identityOf(quest, taskTree, index);
   }

   static String keyVerdict(Quest quest, TaskTree taskTree, CourseStatusIndex index) {
      TreeNodeVisibility.Recognition byTasks = recogniseByTasks(quest);
      if (byTasks.prefix() != null) {
         return QuestTrust.trusts(quest, byTasks.prefix(), taskTree, index) ? byTasks.prefix() : null;
      }

      if (quest != null && quest.getIdentifier() == Quest.QuestIdentifier.QUEST_GAMES) {
         return null;
      }

      if (!byTasks.keysLie() && index != null && questsWithoutGames(taskTree).size() == 1) {
         Set<String> known = index.questPrefixes();
         if (known.size() != 1) {
            return null;
         }

         String candidate = known.iterator().next();
         Set<Integer> skeletonLevels = new HashSet<>();

         for (Level level : levelsOf(quest)) {
            if (level != null && level.getIdentifier() != null) {
               skeletonLevels.add(level.getIdentifier());
            }
         }

         return LevelNumbering.indexLooksLikeSkeleton(index.levelsKnown(candidate), skeletonLevels) ? candidate : null;
      } else {
         return null;
      }
   }

   public static List<String> questVerdicts(TaskTree taskTree, CourseStatusIndex index) {
      List<String> verdicts = new ArrayList<>();

      for (Quest quest : questsOf(taskTree)) {
         verdicts.add(questPrefixOf(quest, taskTree, index));
      }

      return verdicts;
   }

   public static Set<Integer> levelsHiddenByFilters(String questPrefix, List<TaskTree.Filter> activeFilters, CourseStatusIndex index) {
      return questPrefix != null
            && activeFilters != null
            && !activeFilters.isEmpty()
            && !activeFilters.contains(TaskTree.Filter.ALL)
            && index != null
            && !index.isEmpty()
            && !index.looksTruncated()
         ? index.levelsWithoutMatches(questPrefix, TaskTree.Filter.getPredicateForStatuses(activeFilters))
         : Set.of();
   }

   public static boolean tasksLoaded(Level level) {
      return level != null && level.getTasks() != null;
   }

   public static boolean levelsLoaded(Quest quest) {
      return quest != null && quest.getLevels() != null;
   }

   public static List<Task> tasksOf(Level level) {
      return level != null && level.getTasks() != null ? level.getTasks() : Collections.emptyList();
   }

   public static List<Level> levelsOf(Quest quest) {
      return quest != null && quest.getLevels() != null ? quest.getLevels() : Collections.emptyList();
   }

   public static List<Quest> questsOf(TaskTree taskTree) {
      return taskTree != null && taskTree.getQuestList() != null ? taskTree.getQuestList() : Collections.emptyList();
   }

   public static List<Quest> questsWithoutGames(TaskTree taskTree) {
      List<Quest> out = new ArrayList<>();

      for (Quest quest : questsOf(taskTree)) {
         if (quest != null && quest.getIdentifier() != Quest.QuestIdentifier.QUEST_GAMES) {
            out.add(quest);
         }
      }

      return out;
   }

   record Recognition(String prefix, boolean keysLie) {
      static final TreeNodeVisibility.Recognition NOTHING_LOADED = new TreeNodeVisibility.Recognition(null, false);
      static final TreeNodeVisibility.Recognition LYING = new TreeNodeVisibility.Recognition(null, true);
   }
}
