package com.homework.plugin.client.dto;

import java.util.Map;

public class TaskConditionInfo {
   public Integer id;
   public String key;
   public Map<String, String> alternatives;
   public TaskConditionInfo.ContentTaskType type;
   public String pictureUrl;
   public String title;
   public String description;
   public TaskConditionInfo.LanguageInfo language;
   public String teacher;
   public Integer reward;
   public TaskConditionInfo.Complexity complexity;
   public Double rating;
   public TaskConditionInfo.TaskStatus userStatus;
   public TaskConditionInfo.TaskQuestInfo quest;
   public PremiumRequired premiumRequired;
   public String condition;
   public String conditionHtml;
   public String videoLink;
   public TaskValidationRequirementInfo[] requirements;
   public double averageAttempt;
   public int totalSolved;

   public enum Complexity {
      UNKNOWN,
      EASY,
      MEDIUM,
      HARD,
      FUTURE;
   }

   public enum ContentTaskType {
      UNKNOWN,
      TYPING,
      PRACTIC,
      HOMEWORK,
      BONUS,
      BIG_PROJECT,
      VIDEO,
      PAIR_WORK,
      GWT_GRAPHIC,
      PROJECT,
      TUTORIAL,
      WEBINAR,
      PYTHON,
      FRONTEND,
      DOCKER,
      SQL,
      C_SHARP,
      JAVA_25,
      CHATGPT_APPS,
      GO,
      KOTLIN,
      CPP,
      SWIFT,
      SPRING,
      CLAUDE_CODE,
      PYTHON_2026,
      JAVA_2026,
      DOCKER_2026,
      GIT_2026;
   }

   public enum LanguageInfo {
      UNKNOWN,
      ENGLISH,
      GERMAN,
      SPANISH,
      HINDI,
      FRENCH,
      PORTUGUESE,
      POLISH,
      BENGALI,
      PUNJABI,
      CHINESE,
      ITALIAN,
      INDONESIAN,
      MARATHI,
      TAMIL,
      TELUGU,
      JAPANESE,
      KOREAN,
      URDU,
      TAIWANESE,
      NETHERLANDS,
      RUSSIAN,
      UKRAINIAN;
   }

   private static class TaskQuestInfo {
      public Integer id;
      public String key;
      public String title;
      public Integer level;
      public Integer lesson;
      public String lectureKey;
   }

   public enum TaskStatus {
      UNKNOWN,
      ASSIGNED,
      IN_PROGRESS,
      SOLVED_FINAL,
      ASSIGNED_HIDDEN,
      PREASSIGNED,
      RESTRICTED,
      DISABLED,
      SOLVED;
   }
}
