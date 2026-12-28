package com.homework.plugin.task;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.CourseQuestInfo;
import com.homework.plugin.client.dto.QuestLevelInfo;
import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.ui.PluginNotifications;
import com.intellij.openapi.application.ApplicationManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.logging.Logger;

public final class CourseSkeletonLoader {
   private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   private CourseSkeletonLoader() {
   }

   public static TaskTree load() {
      PluginHttpClient client = PluginHttpClient.getInstance();
      List<CourseQuestInfo> quests = client.getCourseQuests();
      if (!Objects.isNull(quests) && !quests.isEmpty()) {
         List<String> failedQuests = new ArrayList<>();
         Map<String, List<QuestLevelInfo>> levels = QuestLevelsFetch.fetchAll(quests, client::getQuestLevels, (questKey, failure) -> {
            failedQuests.add(questKey);
            if (failure == null) {
               LOG.log(java.util.logging.Level.WARNING, "Levels of " + questKey + " did not arrive");
            } else {
               LOG.log(java.util.logging.Level.WARNING, "Levels of " + questKey + " did not arrive", failure);
            }
         });
         retryFailedQuests(client, levels, failedQuests);
         TaskTree skeleton = CourseSkeleton.build(quests, levels);
         if (!TaskTrees.hasLevels(skeleton)) {
            LOG.log(java.util.logging.Level.WARNING, "Course skeleton has no levels; not adding the games section to it");
            return skeleton;
         }

         if (!failedQuests.isEmpty()) {
            tellTheStudentTheCourseIsIncomplete(failedQuests);
         }

         List<TaskInfo> games = null;

         try {
            if (client.isGamesSectionNeeded()) {
               games = client.getGamesMap();
            }
         } catch (Exception gamesFailed) {
            LOG.log(java.util.logging.Level.WARNING, "Games section did not arrive; the course is shown without it", gamesFailed);
         }

         int gamesAdded = GamesSection.mergeInto(skeleton, games);
         LOG.log(
            java.util.logging.Level.INFO,
            "Course skeleton received: "
               + skeleton.getQuestList().size()
               + " quest(s), "
               + levels.values().stream().mapToInt(List::size).sum()
               + " level(s)"
               + (gamesAdded > 0 ? ", plus " + gamesAdded + " game task(s)" : "")
         );
         return skeleton;
      } else {
         LOG.log(java.util.logging.Level.WARNING, "Course quests did not arrive; the skeleton cannot be built");
         return new TaskTree();
      }
   }

   private static void retryFailedQuests(PluginHttpClient client, Map<String, List<QuestLevelInfo>> levels, List<String> failedQuests) {
      if (!failedQuests.isEmpty()) {
         if (Thread.currentThread().isInterrupted()) {
            LOG.log(java.util.logging.Level.INFO, "Skeleton assembly was interrupted; the failed quests are not retried");
         } else {
            LOG.log(java.util.logging.Level.INFO, "Retrying levels of " + failedQuests.size() + " quest(s)");
            List<CourseQuestInfo> toRetry = new ArrayList<>();

            for (String questKey : failedQuests) {
               CourseQuestInfo quest = new CourseQuestInfo();
               quest.key = questKey;
               toRetry.add(quest);
            }

            Map<String, List<QuestLevelInfo>> retried = QuestLevelsFetch.fetchAll(
               toRetry,
               client::getQuestLevels,
               (questKeyx, failure) -> LOG.log(
                  java.util.logging.Level.WARNING,
                  "Retry for levels of " + questKeyx + " failed too: " + (failure == null ? "empty answer" : failure.getMessage())
               )
            );

            for (Entry<String, List<QuestLevelInfo>> entry : retried.entrySet()) {
               if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                  levels.put(entry.getKey(), entry.getValue());
                  failedQuests.remove(entry.getKey());
                  LOG.log(java.util.logging.Level.INFO, "Levels of " + entry.getKey() + " arrived on the second try");
               }
            }
         }
      }
   }

   private static void tellTheStudentTheCourseIsIncomplete(List<String> failedQuests) {
      try {
         LOG.log(java.util.logging.Level.WARNING, "Course skeleton is incomplete, quests missing: " + failedQuests);
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         String product = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("product.title");
         PluginNotifications.warn(product, localizer.getString("course.quests.incomplete"));
      } catch (Exception e) {
         LOG.log(java.util.logging.Level.WARNING, "Cannot tell the student that the course is incomplete", e);
      }
   }
}
