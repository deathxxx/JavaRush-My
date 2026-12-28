package com.homework.plugin.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class Level {
   private Integer identifier;
   private String title;
   private List<Task> tasks;
   private String skeletonStatus;

   public Level() {
   }

   public Level(Integer identifier, String title) {
      this(identifier, title, null);
   }

   public Level(Integer identifier, String title, List<Task> tasks) {
      this.identifier = identifier;
      this.title = title;
      this.tasks = tasks;
   }

   public Integer getIdentifier() {
      return this.identifier;
   }

   public void setIdentifier(Integer identifier) {
      this.identifier = identifier;
   }

   public String getTitle() {
      return this.title;
   }

   public void setTitle(String title) {
      this.title = title;
   }

   public List<Task> getTasks() {
      return this.tasks;
   }

   public void setTasks(List<Task> tasks) {
      this.tasks = tasks;
   }

   public void addTasks(Task... tasks) {
      if (Objects.nonNull(tasks)) {
         if (this.tasks == null) {
            this.tasks = new ArrayList<>();
         }

         this.tasks.addAll(Arrays.asList(tasks));
      }
   }

   @JsonIgnore
   public String getSkeletonStatus() {
      return this.skeletonStatus;
   }

   public void setSkeletonStatus(String skeletonStatus) {
      this.skeletonStatus = skeletonStatus;
   }
}
