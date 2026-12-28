package com.homework.plugin.task;

import java.util.List;

public final class QuestLookup {
   private QuestLookup() {
   }

   public static Quest find(List<Quest> quests, String serverKey, Quest.QuestIdentifier questKey) {
      if (quests == null) {
         return null;
      }

      boolean hasServerKey = serverKey != null && !serverKey.isBlank();
      if (hasServerKey) {
         for (Quest quest : quests) {
            if (quest != null && serverKey.equals(quest.questKeyForServer())) {
               return quest;
            }
         }

         return null;
      } else {
         for (Quest quest : quests) {
            if (quest != null && quest.getIdentifier() == questKey) {
               return quest;
            }
         }

         return null;
      }
   }
}
