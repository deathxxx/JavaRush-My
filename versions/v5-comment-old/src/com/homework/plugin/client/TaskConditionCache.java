package com.homework.plugin.client;

import com.homework.plugin.client.dto.TaskConditionInfo;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

public final class TaskConditionCache {
   static final int LIMIT = 50;
   private static final Map<String, TaskConditionInfo> CACHE = new LinkedHashMap<String, TaskConditionInfo>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, TaskConditionInfo> eldest) {
         return this.size() > 50;
      }
   };

   private TaskConditionCache() {
   }

   public static synchronized TaskConditionInfo get(String taskKey) {
      return taskKey == null ? null : CACHE.get(taskKey);
   }

   public static synchronized void remember(String taskKey, TaskConditionInfo condition) {
      if (taskKey != null && condition != null && condition.conditionHtml != null && !condition.conditionHtml.isBlank()) {
         CACHE.put(taskKey, condition);
      }
   }

   public static synchronized void forgetAll() {
      CACHE.clear();
   }

   public static synchronized int size() {
      return CACHE.size();
   }
}
