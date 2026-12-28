package com.homework.plugin.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Quest {
   private Quest.QuestIdentifier identifier;
   private String title;
   private List<Level> levels;
   private String serverKey;

   public Quest() {
   }

   public Quest(Quest.QuestIdentifier identifier, String title) {
      this(identifier, title, null);
   }

   public Quest(Quest.QuestIdentifier identifier, String title, List<Level> levels) {
      this.identifier = identifier;
      this.title = title;
      this.levels = levels;
   }

   public Quest.QuestIdentifier getIdentifier() {
      return this.identifier;
   }

   @JsonIgnore
   public String getServerKey() {
      return this.serverKey;
   }

   public void setServerKey(String serverKey) {
      this.serverKey = serverKey;
   }

   @JsonIgnore
   public String questKeyForServer() {
      if (this.serverKey != null && !this.serverKey.isBlank()) {
         return this.serverKey;
      } else {
         return this.identifier != null && this.identifier != Quest.QuestIdentifier.UNKNOWN ? this.identifier.name() : null;
      }
   }

   public void setIdentifier(Quest.QuestIdentifier identifier) {
      this.identifier = identifier;
   }

   public String getTitle() {
      return this.title != null && this.title.startsWith("Java Syntax") ? "Java Syntax" : this.title;
   }

   public void setTitle(String title) {
      this.title = title;
   }

   public List<Level> getLevels() {
      return this.levels;
   }

   public void setLevels(List<Level> levels) {
      this.levels = levels;
   }

   public void addLevels(Level... levels) {
      if (Objects.nonNull(levels)) {
         if (this.levels == null) {
            this.levels = new ArrayList<>();
         }

         this.levels.addAll(Arrays.asList(levels));
      }
   }

   public enum QuestIdentifier {
      UNKNOWN,
      QUEST_JAVA_SYNTAX,
      QUEST_JAVA_SYNTAX_LOW,
      QUEST_JAVA_SYNTAX_HEIGHT,
      QUEST_JAVA_CORE,
      QUEST_JAVA_MULTITHREADING,
      QUEST_JAVA_COLLECTIONS,
      QUEST_JAVA_8,
      QUEST_JSP_SERVLETS,
      QUEST_JRU_SPRING,
      QUEST_JRU_HIBERNATE,
      QUEST_BUILD_TOOLS,
      QUEST_ANDROID,
      QUEST_GAMES,
      QUEST_SQL_HIBERNATE_PUBLIC,
      QUEST_SPRING_PUBLIC,
      QUEST_HARVARD_CS50,
      QUEST_GOOGLE_ANDROID,
      QUEST_TUTORIAL,
      QUEST_JAVA_SYNTAX_PRO,
      QUEST_WELCOME_QUIZZES,
      QUEST_JRU_JAVA_PROFESSIONAL,
      QUEST_JRU_FINAL_PROJECT,
      QUEST_SEO,
      QUEST_PYTHON_1,
      QUEST_PYTHON_2,
      QUEST_PYTHON_3,
      QUEST_PYTHON_4,
      QUEST_PYTHON_5,
      QUEST_PYTHON_6,
      QUEST_FRONTEND_1,
      QUEST_FRONTEND_2,
      QUEST_FRONTEND_3,
      QUEST_FRONTEND_4,
      QUEST_FRONTEND_5,
      QUEST_FRONTEND_6,
      QUEST_DOCKER_1,
      QUEST_SQL_1,
      QUEST_C_SHARP_1,
      QUEST_JAVA_25,
      QUEST_CHATGPT_APPS_1,
      QUEST_GO_1,
      QUEST_KOTLIN_1,
      QUEST_CPP_1,
      QUEST_SWIFT_1,
      QUEST_SPRING_1,
      QUEST_SPRING_2,
      QUEST_SPRING_3,
      QUEST_SPRING_4,
      QUEST_SPRING_5,
      QUEST_SPRING_6,
      QUEST_SPRING_7,
      QUEST_SPRING_8,
      QUEST_SPRING_9;

      public static Quest.QuestIdentifier ofServerKey(String serverKey) {
         if (serverKey != null && !serverKey.isBlank()) {
            try {
               return valueOf(serverKey.trim());
            } catch (IllegalArgumentException unknownQuest) {
               return UNKNOWN;
            }
         } else {
            return UNKNOWN;
         }
      }
   }
}
