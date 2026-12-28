package com.homework.plugin.task;

import java.util.List;
import java.util.Objects;

public final class StatusArrival {
   private StatusArrival() {
   }

   public static boolean shouldRebuildTree(List<String> before, List<String> after) {
      return before != null && after != null ? !Objects.equals(before, after) : false;
   }
}
