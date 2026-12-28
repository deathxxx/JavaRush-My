package com.homework.plugin.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.homework.plugin.client.dto.PremiumRequired;
import com.homework.plugin.client.dto.TaskValidationRequirementInfo;

public class Task {
   private String key;
   private Teacher teacher;
   private TaskStatus taskStatus;
   private int reward;
   private String title;
   private String questTitle;
   private int level;
   private int lesson;
   private double rating;
   private Complexity complexity;
   private TaskValidationRequirementInfo[] requirements;
   private String condition;
   private String conditionHtml;
   private PremiumRequired premiumRequired;

   public Task() {
   }

   public Task(
      String key,
      Teacher teacher,
      TaskStatus taskStatus,
      int reward,
      String title,
      String questTitle,
      int level,
      int lesson,
      double rating,
      Complexity complexity,
      TaskValidationRequirementInfo[] requirements,
      String condition,
      String conditionHtml,
      PremiumRequired premiumRequired
   ) {
      this.key = key;
      this.teacher = teacher;
      this.taskStatus = taskStatus;
      this.reward = reward;
      this.title = title;
      this.questTitle = questTitle;
      this.level = level;
      this.lesson = lesson;
      this.rating = rating;
      this.complexity = complexity;
      this.requirements = requirements;
      this.condition = condition;
      this.conditionHtml = conditionHtml;
      this.premiumRequired = premiumRequired;
   }

   public String getKey() {
      return this.key;
   }

   @JsonIgnore
   public String getNormalizedKey() {
      return PartKey.withoutSuffix(this.key);
   }

   public void setKey(String key) {
      this.key = key;
   }

   public Teacher getTeacher() {
      return this.teacher;
   }

   public void setTeacher(Teacher teacher) {
      this.teacher = teacher;
   }

   public TaskStatus getTaskStatus() {
      return this.taskStatus;
   }

   public void setTaskStatus(TaskStatus taskStatus) {
      this.taskStatus = taskStatus;
   }

   public int getReward() {
      return this.reward;
   }

   public void setReward(int reward) {
      this.reward = reward;
   }

   public String getTitle() {
      return this.title;
   }

   public void setTitle(String title) {
      this.title = title;
   }

   public String getQuestTitle() {
      return this.questTitle;
   }

   public void setQuestTitle(String questTitle) {
      this.questTitle = questTitle;
   }

   public int getLevel() {
      return this.level;
   }

   public void setLevel(int level) {
      this.level = level;
   }

   public int getLesson() {
      return this.lesson;
   }

   public void setLesson(int lesson) {
      this.lesson = lesson;
   }

   public double getRating() {
      return this.rating;
   }

   public void setRating(double rating) {
      this.rating = rating;
   }

   public Complexity getComplexity() {
      return this.complexity;
   }

   public void setComplexity(Complexity complexity) {
      this.complexity = complexity;
   }

   public TaskValidationRequirementInfo[] getRequirements() {
      return this.requirements;
   }

   public void setRequirements(TaskValidationRequirementInfo[] requirements) {
      this.requirements = requirements;
   }

   public String getCondition() {
      return this.condition;
   }

   public void setCondition(String condition) {
      this.condition = condition;
   }

   public String getConditionHtml() {
      return this.conditionHtml;
   }

   public void setConditionHtml(String conditionHtml) {
      this.conditionHtml = conditionHtml;
   }

   public PremiumRequired getPremiumRequired() {
      return this.premiumRequired;
   }

   public void setPremiumRequired(PremiumRequired premiumRequired) {
      this.premiumRequired = premiumRequired;
   }
}
