package com.homework.plugin.visualtree;

public final class TaskPlace {
   private TaskPlace() {
   }

   public static String cardKey(int level, int lesson) {
      return lesson > 0 ? "task.info.card" : "task.info.card.level";
   }

   public static boolean cardSaysAnything(int level) {
      return hasLevel(level);
   }

   public static Object[] cardArguments(int level, int lesson) {
      if (!hasLevel(level)) {
         return new Object[0];
      } else {
         return lesson > 0 ? new Object[]{level, lesson} : new Object[]{level};
      }
   }

   public static String previewKey(int level, int lesson) {
      if (level <= 0) {
         return "task.info.preview.quest";
      } else {
         return lesson > 0 ? "task.info.pattern" : "task.info.preview.level";
      }
   }

   public static Object[] previewArguments(String questTitle, int level, int lesson) {
      if (level <= 0) {
         return new Object[]{questTitle};
      } else {
         return lesson > 0 ? new Object[]{questTitle, level, lesson} : new Object[]{questTitle, level};
      }
   }

   public static boolean hasLevel(int level) {
      return level > 0;
   }
}
