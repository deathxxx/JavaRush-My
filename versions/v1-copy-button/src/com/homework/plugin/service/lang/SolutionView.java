package com.homework.plugin.service.lang;

import com.homework.plugin.client.TaskFileV2Check;
import com.homework.plugin.client.dto.v2.TaskFileV2;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongFunction;

public final class SolutionView {
   private SolutionView() {
   }

   public static SolutionView.Prepared prepare(TaskFileV2[] records, String taskKeyPath, boolean marathon, LongFunction<String> linkStub, String badStub) {
      List<SolutionView.Shown> files = new ArrayList<>();
      Set<String> skip = new HashSet<>();

      for (TaskFileV2 record : records) {
         if (record != null && record.path != null && !record.path.isEmpty()) {
            String relative = relative(record.path, taskKeyPath, marathon);
            if (!TaskFileV2Check.readonly(record) && (record.url != null || "text".equals(TaskFileV2Check.kind(record)))) {
               files.add(new SolutionView.Shown(relative, contentOf(record, linkStub, badStub)));
            } else {
               skip.add(relative);
            }
         }
      }

      return new SolutionView.Prepared(List.copyOf(files), Set.copyOf(skip));
   }

   public static boolean copiesFromUser(String relative, boolean directory, long length, Set<String> skip) {
      return directory ? true : (relative == null || !skip.contains(relative)) && length <= 1048576L;
   }

   static byte[] contentOf(TaskFileV2 record, LongFunction<String> linkStub, String badStub) {
      long size = record.size == null ? -1L : record.size;
      if (record.url != null) {
         return linkStub.apply(size).getBytes(StandardCharsets.UTF_8);
      }

      try {
         return TaskFileBytes.decodeV2(record.content == null ? "" : record.content);
      } catch (IllegalArgumentException notBase64) {
         return badStub.getBytes(StandardCharsets.UTF_8);
      }
   }

   static String relative(String path, String taskKeyPath, boolean marathon) {
      String pathToParse = marathon ? path.replace("marathon/halloweenbot/", "") : path;
      return pathToParse.replace(taskKeyPath + "/", "");
   }

   public record Prepared(List<SolutionView.Shown> files, Set<String> skipInUserCopy) {
   }

   public record Shown(String relativePath, byte[] content) {
   }
}
