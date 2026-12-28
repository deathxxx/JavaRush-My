package com.homework.plugin.task;

import com.homework.plugin.client.dto.CourseQuestInfo;
import com.homework.plugin.client.dto.QuestLevelInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class CourseSkeleton {
   private CourseSkeleton() {
   }

   public static TaskTree build(List<CourseQuestInfo> quests, Map<String, List<QuestLevelInfo>> levelsByQuestKey) {
      TaskTree tree = new TaskTree();
      List<Quest> questList = new ArrayList<>();
      if (quests != null) {
         for (CourseQuestInfo questInfo : quests) {
            Quest quest = questOf(questInfo, levelsByQuestKey);
            if (quest != null) {
               questList.add(quest);
            }
         }
      }

      tree.setQuestList(questList);
      return tree;
   }

   private static Quest questOf(CourseQuestInfo questInfo, Map<String, List<QuestLevelInfo>> levelsByQuestKey) {
      if (questInfo != null && questInfo.key != null && !questInfo.key.isBlank()) {
         Quest.QuestIdentifier identifier = identifierOf(questInfo.key);
         Quest quest = new Quest(identifier, questInfo.title);
         quest.setServerKey(questInfo.key);
         quest.setLevels(levelsOf(questInfo, levelsByQuestKey));
         return quest;
      } else {
         return null;
      }
   }

   private static List<Level> levelsOf(CourseQuestInfo questInfo, Map<String, List<QuestLevelInfo>> levelsByQuestKey) {
      List<Level> levels = new ArrayList<>();
      if (levelsByQuestKey == null) {
         return levels;
      }

      List<QuestLevelInfo> source = levelsByQuestKey.get(questInfo.key);
      if (source == null) {
         return levels;
      }

      for (QuestLevelInfo levelInfo : source) {
         if (levelInfo != null && levelInfo.level != null) {
            levels.add(withSkeletonStatus(new Level(levelInfo.level, levelInfo.title), levelInfo.userStatus));
         }
      }

      return levels;
   }

   private static Quest.QuestIdentifier identifierOf(String key) {
      try {
         return Quest.QuestIdentifier.valueOf(key);
      } catch (IllegalArgumentException unknownQuest) {
         return Quest.QuestIdentifier.UNKNOWN;
      }
   }

   private static Level withSkeletonStatus(Level level, String userStatus) {
      level.setSkeletonStatus(userStatus);
      return level;
   }
}
