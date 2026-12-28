package com.homework.plugin.service;

import com.homework.plugin.task.PartKey;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskFolder;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import java.util.HashSet;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;

public class BigTasksService {
   private Set<String> bigTasksDownloaded;
   private static final String STUDENT_SEPARATOR = "|";

   public boolean isBigTask(Task task) {
      return PartKey.isPart(task.getKey());
   }

   public synchronized Set<String> getBigTasksDownloaded() {
      if (Objects.isNull(this.bigTasksDownloaded)) {
         this.bigTasksDownloaded = this.settings().getBigTaskDownloaded();
      }

      return this.bigTasksDownloaded;
   }

   public synchronized void notifyBigTaskDownloaded(Task task) {
      if (this.isBigTask(task)) {
         this.markPart(task.getKey());
      }
   }

   public synchronized void markPart(String partKey) {
      if (PartKey.isPart(partKey)) {
         Set<String> bigTasksDownloadedActual = this.getBigTasksDownloaded();
         bigTasksDownloadedActual.add(this.markOf(partKey));
         this.persist(bigTasksDownloadedActual);
      }
   }

   public synchronized boolean isMarked(String partKey) {
      return marked(this.getBigTasksDownloaded(), this.currentUserId(), partKey);
   }

   private String markOf(String taskKey) {
      return markFor(this.currentUserId(), taskKey);
   }

   static String markFor(String userId, String taskKey) {
      if (taskKey == null) {
         return "";
      } else {
         return userId != null && !userId.isBlank() ? userId + "|" + taskKey : taskKey;
      }
   }

   public synchronized boolean shouldOverride(Task task) {
      return overrides(this.getBigTasksDownloaded(), this.currentUserId(), task.getKey());
   }

   static boolean overrides(Set<String> marks, String userId, String taskKey) {
      return !PartKey.isPart(taskKey) ? false : !marked(marks, userId, taskKey);
   }

   static boolean marked(Set<String> marks, String userId, String taskKey) {
      Set<String> known = Objects.isNull(marks) ? Set.of() : marks;
      return taskKey != null && (known.contains(markFor(userId, taskKey)) || known.contains(taskKey));
   }

   public synchronized boolean beforeOpening(Task task, TaskFolder folder) {
      return beforeOpening(this.getBigTasksDownloaded(), this.currentUserId(), task.getKey(), folder, this::persist);
   }

   static boolean beforeOpening(Set<String> marks, String userId, String taskKey, TaskFolder folder, Consumer<Set<String>> persist) {
      if (folder == TaskFolder.GONE) {
         forgetOwnPartsAfter(marks, userId, taskKey, persist);
      }

      return folder != TaskFolder.FILES || overrides(marks, userId, taskKey);
   }

   public synchronized void forgetOwnPartsAfter(String partKey) {
      if (partKey != null) {
         forgetOwnPartsAfter(this.getBigTasksDownloaded(), this.currentUserId(), partKey, this::persist);
      }
   }

   static void forgetOwnPartsAfter(Set<String> marks, String userId, String partKey, Consumer<Set<String>> persist) {
      Set<String> forget = ownPartsAfter(marks, userId, partKey);
      if (!forget.isEmpty() && marks.removeAll(forget)) {
         persist.accept(marks);
      }
   }

   static Set<String> ownPartsAfter(Set<String> marks, String userId, String taskKey) {
      Set<String> result = new HashSet<>();
      OptionalInt opened = PartKey.number(taskKey);
      if (!Objects.isNull(marks) && !opened.isEmpty() && !Objects.isNull(userId) && !userId.isBlank()) {
         String own = userId + "|";
         String folder = PartKey.withoutSuffix(taskKey);

         for (String mark : marks) {
            if (!Objects.isNull(mark) && mark.startsWith(own)) {
               String key = mark.substring(own.length());
               OptionalInt number = PartKey.number(key);
               if (number.isPresent() && number.getAsInt() > opened.getAsInt() && PartKey.withoutSuffix(key).equals(folder)) {
                  result.add(mark);
               }
            }
         }

         return result;
      } else {
         return result;
      }
   }

   private String currentUserId() {
      return this.settings().getUserId();
   }

   private void persist(Set<String> marks) {
      this.settings().setBigTaskDownloaded(marks);
   }

   PropertiesPersistenceService settings() {
      return (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
   }

   public synchronized void forgetDownloaded(Task task) {
      if (this.isBigTask(task)) {
         Set<String> downloaded = this.getBigTasksDownloaded();
         Set<String> toForget = partsOf(downloaded, this.currentUserId(), task.getNormalizedKey());
         if (!toForget.isEmpty()) {
            downloaded.removeAll(toForget);
            this.persist(downloaded);
         }
      }
   }

   static Set<String> partsOf(Set<String> downloaded, String userId, String normalizedKey) {
      if (!Objects.isNull(downloaded) && !Objects.isNull(normalizedKey) && !normalizedKey.isEmpty()) {
         String own = !Objects.isNull(userId) && !userId.isBlank() ? userId + "|" : null;
         Set<String> result = new HashSet<>();

         for (String mark : downloaded) {
            if (!Objects.isNull(mark)) {
               String key = !mark.contains("|") ? mark : (own != null && mark.startsWith(own) ? mark.substring(own.length()) : null);
               if (PartKey.isPart(key) && PartKey.withoutSuffix(key).equals(normalizedKey)) {
                  result.add(mark);
               }
            }
         }

         return result;
      } else {
         return Set.of();
      }
   }
}
