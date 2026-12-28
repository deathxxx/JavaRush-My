package com.homework.plugin.visualtree;

import com.homework.plugin.ui.HtmlSafeText;

public final class TaskTooltip {
   private TaskTooltip() {
   }

   public static String textFor(String title, String questTitle, int level, int lesson) {
      return textFor(title, questTitle, level, lesson, 0, null);
   }

   public static String textFor(String title, String questTitle, int level, int lesson, int reward, String darkMatterHint) {
      if (title != null && !title.isBlank()) {
         StringBuilder text = new StringBuilder("<html>").append(HtmlSafeText.escape(title));
         String place = place(questTitle, level, lesson);
         if (!place.isEmpty()) {
            text.append("<br>").append(place);
         }

         if (reward > 0 && darkMatterHint != null && !darkMatterHint.isBlank()) {
            text.append("<br>").append("x").append(reward).append(" — ").append(HtmlSafeText.escape(darkMatterHint));
         }

         return text.append("</html>").toString();
      } else {
         return null;
      }
   }

   private static String place(String questTitle, int level, int lesson) {
      StringBuilder place = new StringBuilder();
      if (questTitle != null && !questTitle.isBlank()) {
         place.append(HtmlSafeText.escape(questTitle));
      }

      if (level > 0) {
         if (place.length() > 0) {
            place.append(", ");
         }

         place.append(level);
         if (lesson > 0) {
            place.append('.').append(lesson);
         }
      }

      return place.toString();
   }

   public static String forModule(String title, String displayText) {
      return displayText != null && !displayText.isBlank() && !displayText.equals(title) ? "<html>" + HtmlSafeText.escape(displayText) + "</html>" : null;
   }
}
