package com.homework.plugin.task;

import java.util.Objects;

public final class LevelLoadDecision {
   private LevelLoadDecision() {
   }

   public static boolean shouldLoad(Level level, boolean alreadyRequested) {
      return !alreadyRequested && !TreeNodeVisibility.tasksLoaded(level);
   }

   public static boolean shouldRefreshAfterMerge(String prefixBefore, String prefixAfter) {
      return !Objects.equals(prefixBefore, prefixAfter);
   }

   public static String levelKey(Quest.QuestIdentifier questKey, Integer levelNumber) {
      return levelKey(questKey == null ? null : questKey.name(), levelNumber);
   }

   public static String levelKey(String questKey, Integer levelNumber) {
      return questKey + "#" + levelNumber;
   }
}
