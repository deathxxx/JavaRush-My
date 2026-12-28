package com.homework.plugin.toolwindow.filter;

import com.homework.plugin.task.TaskTree;
import java.util.EnumSet;
import java.util.Set;

public final class FilterChipsRule {
   private FilterChipsRule() {
   }

   public static Set<TaskTree.Filter> afterClick(Set<TaskTree.Filter> active, TaskTree.Filter clicked, boolean nowSelected) {
      Set<TaskTree.Filter> result = active == null ? EnumSet.noneOf(TaskTree.Filter.class) : EnumSet.copyOf(active);
      if (clicked == TaskTree.Filter.ALL) {
         return EnumSet.of(TaskTree.Filter.ALL);
      }

      if (nowSelected) {
         result.remove(TaskTree.Filter.ALL);
         result.add(clicked);
      } else {
         result.remove(clicked);
      }

      if (result.isEmpty()) {
         result.add(TaskTree.Filter.ALL);
      }

      return result;
   }
}
