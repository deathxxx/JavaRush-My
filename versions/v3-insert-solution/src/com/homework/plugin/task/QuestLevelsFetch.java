package com.homework.plugin.task;

import com.homework.plugin.client.dto.CourseQuestInfo;
import com.homework.plugin.client.dto.QuestLevelInfo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BiConsumer;
import java.util.function.Function;

public final class QuestLevelsFetch {
   static final int PARALLEL_LIMIT = 4;

   private QuestLevelsFetch() {
   }

   public static Map<String, List<QuestLevelInfo>> fetchAll(
      List<CourseQuestInfo> quests, Function<String, List<QuestLevelInfo>> loader, BiConsumer<String, Throwable> onFailure
   ) {
      Map<String, List<QuestLevelInfo>> levels = new LinkedHashMap<>();
      if (quests != null && !quests.isEmpty()) {
         List<String> keys = new ArrayList<>();

         for (CourseQuestInfo quest : quests) {
            if (quest != null && quest.key != null) {
               keys.add(quest.key);
            }
         }

         if (keys.isEmpty()) {
            return levels;
         }

         if (keys.size() == 1) {
            collect(levels, keys.get(0), () -> loader.apply(keys.get(0)), onFailure);
            return levels;
         }

         ExecutorService pool = Executors.newFixedThreadPool(Math.min(keys.size(), 4), runnable -> {
            Thread thread = new Thread(runnable, "JavaRush plugin quest levels");
            thread.setDaemon(true);
            return thread;
         });

         try {
            Map<String, Future<List<QuestLevelInfo>>> pending = new LinkedHashMap<>();

            for (String key : keys) {
               pending.put(key, pool.submit(() -> loader.apply(key)));
            }

            for (Entry<String, Future<List<QuestLevelInfo>>> entry : pending.entrySet()) {
               collect(levels, entry.getKey(), entry.getValue()::get, onFailure);
               if (Thread.currentThread().isInterrupted()) {
                  break;
               }
            }
         } finally {
            if (Thread.currentThread().isInterrupted()) {
               pool.shutdownNow();
            } else {
               pool.shutdown();
            }
         }

         return levels;
      } else {
         return levels;
      }
   }

   private static void collect(
      Map<String, List<QuestLevelInfo>> levels, String key, Callable<List<QuestLevelInfo>> result, BiConsumer<String, Throwable> onFailure
   ) {
      try {
         List<QuestLevelInfo> questLevels = result.call();
         if (questLevels == null) {
            onFailure.accept(key, null);
            return;
         }

         levels.put(key, questLevels);
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
         onFailure.accept(key, interrupted);
      } catch (ExecutionException failed) {
         onFailure.accept(key, failed.getCause() == null ? failed : failed.getCause());
      } catch (Exception failed) {
         onFailure.accept(key, failed);
      }
   }
}
