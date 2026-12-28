package com.homework.plugin.task;

import com.homework.plugin.client.dto.TaskStatusUpdateInfo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Predicate;

public final class CourseStatusIndex {
   private final Map<String, TaskStatus> statusByKey = new HashMap<>();
   private final Map<String, String> titleByKey = new HashMap<>();
   private final Map<String, CourseStatusIndex.ServerRef> serverRefByKey = new HashMap<>();
   private static final String SERVER_IDENTITY_PREFIX = "srv|";
   private final Map<CourseStatusIndex.LevelRef, List<TaskStatus>> statusesByLevel = new HashMap<>();
   private final Map<CourseStatusIndex.LevelRef, Integer> totalByLevel = new HashMap<>();
   private final Map<CourseStatusIndex.LevelRef, Set<String>> keysByLevel = new HashMap<>();
   private final Map<CourseStatusIndex.LevelRef, Integer> solvedByLevel = new HashMap<>();
   private int lastWholeCourseSize;
   private final Map<String, Set<Integer>> wholeCourseLevelsByPrefix = new HashMap<>();

   public int replaceAll(List<TaskStatusUpdateInfo> statuses) {
      return this.replaceAll(statuses, statuses == null ? 0 : statuses.size());
   }

   public int replaceAll(List<TaskStatusUpdateInfo> statuses, int wholeCourseSize) {
      this.clear();
      if (statuses == null) {
         return 0;
      }

      int size = this.absorb(statuses);
      this.lastWholeCourseSize = wholeCourseSize;
      this.wholeCourseLevelsByPrefix.clear();

      for (CourseStatusIndex.LevelRef ref : this.statusesByLevel.keySet()) {
         if (!isServerIdentity(ref.questPrefix())) {
            this.wholeCourseLevelsByPrefix.computeIfAbsent(ref.questPrefix(), key -> new HashSet<>()).add(ref.level());
         }
      }

      return size;
   }

   public int mergePartial(List<TaskStatusUpdateInfo> statuses) {
      return statuses != null && !statuses.isEmpty() ? this.absorb(statuses) : this.statusByKey.size();
   }

   private int absorb(List<TaskStatusUpdateInfo> statuses) {
      for (TaskStatusUpdateInfo status : statuses) {
         if (status != null && status.key != null && status.status != null) {
            this.statusByKey.put(status.key, status.status);
            if (status.title != null && !status.title.isBlank()) {
               this.titleByKey.put(status.key, status.title);
            }

            if (status.quest != null && !status.quest.isBlank() && status.level != null) {
               this.serverRefByKey.put(status.key.toLowerCase(Locale.ROOT), new CourseStatusIndex.ServerRef(status.quest, status.level));
            }
         }
      }

      this.rebuildLevelBuckets();
      return this.statusByKey.size();
   }

   private void rebuildLevelBuckets() {
      this.statusesByLevel.clear();
      this.totalByLevel.clear();
      this.solvedByLevel.clear();
      this.keysByLevel.clear();

      for (Entry<String, TaskStatus> entry : this.statusByKey.entrySet()) {
         String lowered = entry.getKey().toLowerCase(Locale.ROOT);
         OptionalInt level = TaskKey.levelOf(entry.getKey());
         Optional<String> quest = TaskKey.questPrefixOf(entry.getKey());
         if (level.isPresent() && quest.isPresent()) {
            this.addToBucket(new CourseStatusIndex.LevelRef(quest.get(), level.getAsInt()), lowered, entry.getValue());
         }

         CourseStatusIndex.ServerRef server = this.serverRefByKey.get(lowered);
         if (server != null) {
            this.addToBucket(new CourseStatusIndex.LevelRef(serverIdentity(server.quest()), server.level()), lowered, entry.getValue());
         }
      }
   }

   private void addToBucket(CourseStatusIndex.LevelRef ref, String loweredKey, TaskStatus status) {
      this.statusesByLevel.computeIfAbsent(ref, key -> new ArrayList<>()).add(status);
      this.keysByLevel.computeIfAbsent(ref, key -> new HashSet<>()).add(loweredKey);
      this.totalByLevel.merge(ref, 1, Integer::sum);
      if (isSolved(status)) {
         this.solvedByLevel.merge(ref, 1, Integer::sum);
      }
   }

   public static String serverIdentity(String serverQuest) {
      return serverQuest == null ? null : "srv|" + serverQuest;
   }

   public static boolean isServerIdentity(String questIdentity) {
      return questIdentity != null && questIdentity.startsWith("srv|");
   }

   public String serverIdentityOf(String taskKey) {
      if (taskKey == null) {
         return null;
      }

      CourseStatusIndex.ServerRef ref = this.serverRefByKey.get(taskKey.toLowerCase(Locale.ROOT));
      return ref == null ? null : serverIdentity(ref.quest());
   }

   public void clear() {
      this.lastWholeCourseSize = 0;
      this.wholeCourseLevelsByPrefix.clear();
      this.statusByKey.clear();
      this.titleByKey.clear();
      this.serverRefByKey.clear();
      this.statusesByLevel.clear();
      this.totalByLevel.clear();
      this.solvedByLevel.clear();
      this.keysByLevel.clear();
   }

   public TaskStatus statusOf(String taskKey) {
      return taskKey == null ? null : this.statusByKey.get(taskKey);
   }

   public boolean canShowProgress(String questPrefix) {
      return questPrefix != null && !this.looksTruncated();
   }

   public int totalOnLevel(String questPrefix, int level) {
      return questPrefix == null ? 0 : this.totalByLevel.getOrDefault(new CourseStatusIndex.LevelRef(questPrefix, level), 0);
   }

   public int solvedOnLevel(String questPrefix, int level) {
      return questPrefix == null ? 0 : this.solvedByLevel.getOrDefault(new CourseStatusIndex.LevelRef(questPrefix, level), 0);
   }

   public boolean isLevelFullySolved(String questPrefix, int level) {
      int total = this.totalOnLevel(questPrefix, level);
      return total > 0 && this.solvedOnLevel(questPrefix, level) == total;
   }

   public boolean isLevelLocked(String questPrefix, int level) {
      if (questPrefix != null && !this.looksTruncated()) {
         List<TaskStatus> statuses = this.statusesByLevel.get(new CourseStatusIndex.LevelRef(questPrefix, level));
         if (statuses != null && !statuses.isEmpty()) {
            for (TaskStatus status : statuses) {
               if (status == TaskStatus.ASSIGNED
                  || status == TaskStatus.ASSIGNED_HIDDEN
                  || status == TaskStatus.IN_PROGRESS
                  || status == TaskStatus.SOLVED
                  || status == TaskStatus.SOLVED_FINAL) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean knowsTitles() {
      return !this.titleByKey.isEmpty();
   }

   public String titleOf(String taskKey) {
      return taskKey == null ? null : this.titleByKey.get(taskKey);
   }

   public Set<Integer> levelsMatching(String questPrefix, String query) {
      Set<Integer> levels = new HashSet<>();
      if (query != null && !query.isBlank() && questPrefix != null) {
         String needle = TaskSearch.prepare(query);
         boolean byServer = isServerIdentity(questPrefix);

         for (String key : this.statusByKey.keySet()) {
            if (TaskSearch.matchesPrepared(this.titleByKey.get(key), key, needle)) {
               if (byServer) {
                  CourseStatusIndex.ServerRef server = this.serverRefByKey.get(key.toLowerCase(Locale.ROOT));
                  if (server != null && questPrefix.equals(serverIdentity(server.quest()))) {
                     levels.add(server.level());
                  }
               } else {
                  Optional<String> quest = TaskKey.questPrefixOf(key);
                  if (!quest.isEmpty() && quest.get().equals(questPrefix)) {
                     TaskKey.levelOf(key).ifPresent(levels::add);
                  }
               }
            }
         }

         return levels;
      } else {
         return levels;
      }
   }

   public Set<Integer> levelsWithoutMatches(String questPrefix, Predicate<TaskStatus> passes) {
      Set<Integer> hidden = new HashSet<>();
      if (passes != null && questPrefix != null) {
         for (Entry<CourseStatusIndex.LevelRef, List<TaskStatus>> level : this.statusesByLevel.entrySet()) {
            if (questPrefix.equals(level.getKey().questPrefix())) {
               boolean any = false;

               for (TaskStatus status : level.getValue()) {
                  if (passes.test(status)) {
                     any = true;
                     break;
                  }
               }

               if (!any) {
                  hidden.add(level.getKey().level());
               }
            }
         }

         return hidden;
      } else {
         return hidden;
      }
   }

   public boolean looksTruncated() {
      return TaskListTruncation.looksTruncated(this.lastWholeCourseSize);
   }

   public Set<String> questPrefixes() {
      return new HashSet<>(this.wholeCourseLevelsByPrefix.keySet());
   }

   public Set<Integer> levelsKnown(String questPrefix) {
      return questPrefix == null ? new HashSet<>() : new HashSet<>(this.wholeCourseLevelsByPrefix.getOrDefault(questPrefix, Set.of()));
   }

   public Set<String> keysOnLevel(String questPrefix, int level) {
      return questPrefix == null
         ? Set.of()
         : Collections.unmodifiableSet(this.keysByLevel.getOrDefault(new CourseStatusIndex.LevelRef(questPrefix, level), Set.of()));
   }

   public boolean isEmpty() {
      return this.statusByKey.isEmpty();
   }

   public int size() {
      return this.statusByKey.size();
   }

   private static boolean isSolved(TaskStatus status) {
      return status == TaskStatus.SOLVED || status == TaskStatus.SOLVED_FINAL;
   }

   public Set<String> knownKeys() {
      return Collections.unmodifiableSet(this.statusByKey.keySet());
   }

   public OptionalInt serverLevelOf(String taskKey) {
      if (taskKey == null) {
         return OptionalInt.empty();
      }

      CourseStatusIndex.ServerRef ref = this.serverRefByKey.get(taskKey.toLowerCase(Locale.ROOT));
      return ref == null ? OptionalInt.empty() : OptionalInt.of(ref.level());
   }

   public record LevelRef(String questPrefix, int level) {
   }

   private record ServerRef(String quest, int level) {
   }
}
