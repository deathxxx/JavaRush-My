package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public final class Course2026Modules {
   private final String coursePrefix;
   private final List<Course2026Modules.Module> modules;

   private Course2026Modules(String coursePrefix, List<Course2026Modules.Module> modules) {
      this.coursePrefix = coursePrefix;
      this.modules = List.copyOf(modules);
   }

   public String coursePrefix() {
      return this.coursePrefix;
   }

   public List<Course2026Modules.Module> modules() {
      return this.modules;
   }

   public Course2026Modules.Module moduleOf(Quest quest) {
      for (Course2026Modules.Module module : this.modules) {
         if (module.quest() == quest) {
            return module;
         }
      }

      return null;
   }

   public Course2026Modules.Module moduleOfCourseLevel(int courseLevel) {
      for (Course2026Modules.Module module : this.modules) {
         if (module.levels().containsKey(courseLevel)) {
            return module;
         }
      }

      return null;
   }

   public Course2026Modules.Placement placeOf(String taskKey) {
      OptionalInt courseLevel = TaskKey.levelOf(taskKey);
      if (courseLevel.isEmpty()) {
         return null;
      }

      Course2026Modules.Module module = this.moduleOfCourseLevel(courseLevel.getAsInt());
      return module == null ? null : new Course2026Modules.Placement(module.quest(), module.levels().get(courseLevel.getAsInt()));
   }

   public static boolean appliesTo(TaskTree tree, CourseStatusIndex index) {
      if (index != null && !index.isEmpty() && !TreeNodeVisibility.questsWithoutGames(tree).isEmpty()) {
         for (String key : index.knownKeys()) {
            if (!TaskKey.isCourse2026(key)) {
               return false;
            }
         }

         for (Quest quest : TreeNodeVisibility.questsWithoutGames(tree)) {
            for (Level level : TreeNodeVisibility.levelsOf(quest)) {
               for (Task task : TreeNodeVisibility.tasksOf(level)) {
                  if (task != null && task.getKey() != null && !TaskKey.isCourse2026(task.getKey())) {
                     return false;
                  }
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static Course2026Modules.Progress moduleProgress(Course2026Modules.Module module, CourseStatusIndex index) {
      if (module != null && index != null && index.canShowProgress(module.serverIdentity())) {
         int solved = 0;
         int total = 0;

         for (int level : new TreeSet<>(module.levels().values())) {
            solved += index.solvedOnLevel(module.serverIdentity(), level);
            total += index.totalOnLevel(module.serverIdentity(), level);
         }

         return new Course2026Modules.Progress(solved, total);
      } else {
         return Course2026Modules.Progress.NONE;
      }
   }

   public static Course2026Modules.Placement expansionTarget(TaskTree tree, CourseStatusIndex index) {
      NextTask.Choice choice = Course2026Continue.choose(tree, index);
      if (choice instanceof NextTask.Open open) {
         return placeInTree(tree, open.task());
      } else if (choice instanceof NextTask.ByKey byKey) {
         Course2026Modules modules = match(tree, index);
         return modules == null ? null : modules.placeOf(byKey.key());
      } else {
         return null;
      }
   }

   private static Course2026Modules.Placement placeInTree(TaskTree tree, Task target) {
      for (Quest quest : TreeNodeVisibility.questsWithoutGames(tree)) {
         for (Level level : TreeNodeVisibility.levelsOf(quest)) {
            for (Task task : TreeNodeVisibility.tasksOf(level)) {
               if (task == target) {
                  return level.getIdentifier() == null ? null : new Course2026Modules.Placement(quest, level.getIdentifier());
               }
            }
         }
      }

      return null;
   }

   public static Course2026Modules match(TaskTree tree, CourseStatusIndex index) {
      if (index != null && !index.isEmpty()) {
         List<Quest> quests = TreeNodeVisibility.questsWithoutGames(tree);
         if (quests.isEmpty()) {
            return null;
         }

         String coursePrefix = null;
         Map<String, NavigableMap<Integer, Integer>> byServerQuest = new HashMap<>();

         for (String key : index.knownKeys()) {
            if (!TaskKey.isCourse2026(key)) {
               return null;
            }

            Optional<String> prefix = TaskKey.questPrefixOf(key);
            OptionalInt courseLevel = TaskKey.levelOf(key);
            String identity = index.serverIdentityOf(key);
            OptionalInt levelInQuest = index.serverLevelOf(key);
            if (prefix.isEmpty() || courseLevel.isEmpty() || identity == null || levelInQuest.isEmpty()) {
               return null;
            }

            if (coursePrefix == null) {
               coursePrefix = prefix.get();
            } else if (!coursePrefix.equals(prefix.get())) {
               return null;
            }

            Integer before = byServerQuest.computeIfAbsent(identity, ignored -> new TreeMap<>()).put(courseLevel.getAsInt(), levelInQuest.getAsInt());
            if (before != null && before != levelInQuest.getAsInt()) {
               return null;
            }
         }

         if (byServerQuest.size() != quests.size()) {
            return null;
         }

         List<String> order = new ArrayList<>(byServerQuest.keySet());
         order.sort((one, other) -> Integer.compare(byServerQuest.get(one).firstKey(), byServerQuest.get(other).firstKey()));
         List<Course2026Modules.Module> modules = new ArrayList<>();
         int previousLast = Integer.MIN_VALUE;

         for (int position = 0; position < order.size(); position++) {
            String identity = order.get(position);
            NavigableMap<Integer, Integer> levels = byServerQuest.get(identity);
            if (levels.firstKey() <= previousLast || !growsTogether(levels)) {
               return null;
            }

            previousLast = levels.lastKey();
            Quest quest = quests.get(position);
            if (!new HashSet<>(levels.values()).equals(levelNumbersOf(quest))) {
               return null;
            }

            modules.add(new Course2026Modules.Module(position + 1, quest, identity, Collections.unmodifiableNavigableMap(levels)));
         }

         Course2026Modules matched = new Course2026Modules(coursePrefix, modules);
         return loadedTasksAgree(matched, index) ? matched : null;
      } else {
         return null;
      }
   }

   private static boolean growsTogether(NavigableMap<Integer, Integer> levels) {
      int previous = Integer.MIN_VALUE;

      for (int levelInQuest : levels.values()) {
         if (levelInQuest <= previous) {
            return false;
         }

         previous = levelInQuest;
      }

      return true;
   }

   private static Set<Integer> levelNumbersOf(Quest quest) {
      Set<Integer> numbers = new HashSet<>();

      for (Level level : TreeNodeVisibility.levelsOf(quest)) {
         if (level != null && level.getIdentifier() != null) {
            numbers.add(level.getIdentifier());
         }
      }

      return numbers;
   }

   private static boolean loadedTasksAgree(Course2026Modules matched, CourseStatusIndex index) {
      for (Course2026Modules.Module module : matched.modules()) {
         for (Level level : TreeNodeVisibility.levelsOf(module.quest())) {
            for (Task task : TreeNodeVisibility.tasksOf(level)) {
               if (task != null && task.getKey() != null) {
                  if (!TaskKey.isCourse2026(task.getKey())) {
                     return false;
                  }

                  Course2026Modules.Placement placement = matched.placeOf(task.getKey());
                  if (placement != null) {
                     String identity = index.serverIdentityOf(task.getKey());
                     if (placement.quest() != module.quest()
                        || level.getIdentifier() == null
                        || placement.level() != level.getIdentifier()
                        || identity != null && !identity.equals(module.serverIdentity())) {
                        return false;
                     }
                  }
               }
            }
         }
      }

      return true;
   }

   public record Module(int number, Quest quest, String serverIdentity, NavigableMap<Integer, Integer> levels) {
   }

   public record Placement(Quest quest, int level) {
   }

   public record Progress(int done, int total) {
      static final Course2026Modules.Progress NONE = new Course2026Modules.Progress(0, 0);
   }
}
