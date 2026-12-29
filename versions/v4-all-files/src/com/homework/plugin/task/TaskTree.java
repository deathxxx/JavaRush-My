package com.homework.plugin.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.client.dto.TaskStatusUpdateInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TaskTree {
   private List<Quest> questList = new ArrayList<>();
   private transient Map<String, Task> tasksByKey;

   public TaskTree() {
   }

   public TaskTree(List<TaskInfo> taskInfos) {
      this.questList
         .addAll(
            taskInfos.stream()
               .collect(Collectors.groupingBy(t -> {
                  if (Objects.isNull(t.questKey)) {
                     t.questKey = Quest.QuestIdentifier.UNKNOWN;
                  }

                  if (Objects.isNull(t.questServerKey)) {
                     t.questServerKey = t.questKey.name();
                  }

                  if (Objects.isNull(t.level)) {
                     t.level = 0;
                  }

                  return t.questServerKey;
               }, LinkedHashMap::new, Collectors.toList()))
               .values()
               .stream()
               .map(
                  taskInfosQuest -> {
                     Quest.QuestIdentifier questKey = taskInfosQuest.stream().findFirst().orElse(new TaskInfo()).questKey;
                     if (questKey == Quest.QuestIdentifier.QUEST_GAMES) {
                        taskInfosQuest.stream().forEach(taskInfo -> {
                           if (taskInfo.levelTitle == null) {
                              taskInfo.levelTitle = "Engine Games";
                           }

                           if (taskInfo.difficulty == null) {
                              taskInfo.difficulty = Complexity.HARD;
                           }
                        });
                     }

                     if (Objects.isNull(questKey)) {
                        questKey = Quest.QuestIdentifier.UNKNOWN;
                     }

                     Quest quest = new Quest(
                        questKey,
                        taskInfosQuest.stream().findFirst().orElse(new TaskInfo()).questTitle,
                        taskInfosQuest.stream()
                           .collect(Collectors.groupingBy(t -> t.level))
                           .values()
                           .stream()
                           .map(
                              taskInfosLevel -> new Level(
                                 taskInfosLevel.stream().findFirst().orElse(new TaskInfo()).level,
                                 taskInfosLevel.stream().findFirst().orElse(new TaskInfo()).levelTitle,
                                 taskInfosLevel.stream()
                                    .sorted(Comparator.comparing(o -> o.key))
                                    .map(TaskTree::taskInfoToTask)
                                    .sorted(Comparator.comparing(Task::getKey))
                                    .collect(Collectors.toList())
                              )
                           )
                           .sorted(Comparator.comparingInt(Level::getIdentifier))
                           .collect(Collectors.toList())
                     );
                     quest.setServerKey(taskInfosQuest.stream().findFirst().orElse(new TaskInfo()).questServerKey);
                     return quest;
                  }
               )
               .collect(Collectors.toList())
         );
   }

   private Task findTaskByKey(String taskKey) {
      return Objects.isNull(taskKey) ? null : this.index().get(taskKey);
   }

   private Map<String, Task> index() {
      if (Objects.isNull(this.tasksByKey)) {
         Map<String, Task> built = new HashMap<>();

         for (Quest quest : this.questList) {
            if (!Objects.isNull(quest) && !Objects.isNull(quest.getLevels())) {
               for (Level level : quest.getLevels()) {
                  if (!Objects.isNull(level) && !Objects.isNull(level.getTasks())) {
                     for (Task task : level.getTasks()) {
                        if (Objects.nonNull(task) && Objects.nonNull(task.getKey())) {
                           built.putIfAbsent(task.getKey(), task);
                        }
                     }
                  }
               }
            }
         }

         this.tasksByKey = built;
      }

      return this.tasksByKey;
   }

   public StatusRefresh refreshTaskStatuses(List<TaskStatusUpdateInfo> taskStatusUpdateInfos) {
      if (Objects.isNull(taskStatusUpdateInfos)) {
         return StatusRefresh.EMPTY;
      }

      int applied = 0;
      List<Task> changed = new ArrayList<>();

      for (TaskStatusUpdateInfo update : taskStatusUpdateInfos) {
         if (!Objects.isNull(update) && !Objects.isNull(update.status)) {
            Task task = this.findTaskByKey(update.key);
            if (Objects.nonNull(task)) {
               TaskStatus before = task.getTaskStatus();
               task.setTaskStatus(update.status);
               applied++;
               if (before != update.status) {
                  changed.add(task);
               }
            }
         }
      }

      return new StatusRefresh(applied, changed);
   }

   public List<Quest> getQuestList() {
      return this.questList;
   }

   public void setQuestList(List<Quest> questList) {
      this.questList = questList;
      this.forgetIndex();
   }

   public void forgetIndex() {
      this.tasksByKey = null;
   }

   static Task taskInfoToTask(TaskInfo taskInfo) {
      Task task = new Task();
      task.setKey(taskInfo.key);
      task.setTeacher(taskInfo.teacher);
      task.setTaskStatus(taskInfo.status);
      task.setReward(orZero(taskInfo.reward));
      task.setTitle(taskInfo.title);
      task.setQuestTitle(taskInfo.questTitle);
      task.setLevel(orZero(taskInfo.level));
      task.setLesson(orZero(taskInfo.lesson));
      task.setRating(Objects.isNull(taskInfo.rating) ? 0.0 : taskInfo.rating);
      task.setComplexity(taskInfo.difficulty);
      task.setPremiumRequired(taskInfo.premiumRequired);
      return task;
   }

   private static int orZero(Integer value) {
      return Objects.isNull(value) ? 0 : value;
   }

   public Task getTaskByTaskKey(String key) {
      return this.findTaskByKey(key);
   }

   @JsonIgnore
   public List<Task> getTasks() {
      return TreeNodeVisibility.questsOf(this)
         .stream()
         .flatMap(quest -> TreeNodeVisibility.levelsOf(quest).stream())
         .flatMap(level -> TreeNodeVisibility.tasksOf(level).stream())
         .collect(Collectors.toList());
   }

   public enum Filter {
      ALL,
      NEW,
      IN_PROGRESS,
      SOLVED,
      UNAVAILABLE;

      public static Predicate<Task> getPredicateForFilters(List<TaskTree.Filter> filters) {
         Predicate<TaskStatus> byStatus = getPredicateForStatuses(filters);
         return task -> byStatus.test(task.getTaskStatus());
      }

      public static Predicate<TaskStatus> getPredicateForStatuses(List<TaskTree.Filter> filters) {
         return filters.contains(ALL)
            ? status -> true
            : taskStatus -> {
               TaskTree.Filter bucket;
               if (taskStatus == TaskStatus.UNKNOWN
                  || taskStatus == TaskStatus.ASSIGNED_HIDDEN
                  || taskStatus == TaskStatus.DISABLED
                  || taskStatus == TaskStatus.RESTRICTED
                  || taskStatus == TaskStatus.PREASSIGNED) {
                  bucket = UNAVAILABLE;
               } else if (taskStatus == TaskStatus.ASSIGNED) {
                  bucket = NEW;
               } else if (taskStatus == TaskStatus.IN_PROGRESS) {
                  bucket = IN_PROGRESS;
               } else {
                  bucket = SOLVED;
               }

               return filters.contains(bucket);
            };
      }
   }
}
