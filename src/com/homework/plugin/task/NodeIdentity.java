package com.homework.plugin.task;

import java.util.Objects;

public final class NodeIdentity {
   private NodeIdentity() {
   }

   public static Object ofQuest(Quest quest) {
      if (quest == null) {
         return null;
      }

      String serverKey = quest.getServerKey();
      return serverKey != null && !serverKey.isBlank() ? serverKey : quest.getIdentifier();
   }

   public static boolean sameLevel(Level one, Level other) {
      if (one == other) {
         return true;
      } else {
         return one != null && other != null
            ? Objects.equals(one.getTitle(), other.getTitle()) && Objects.equals(one.getIdentifier(), other.getIdentifier())
            : false;
      }
   }

   public static int levelHash(Level level) {
      return level == null ? 0 : Objects.hash(level.getTitle(), level.getIdentifier());
   }
}
