package com.homework.plugin.task;

import java.util.List;

public record StatusRefresh(int applied, List<Task> changed) {
   public static final StatusRefresh EMPTY = new StatusRefresh(0, List.of());

   public StatusRefresh {
      changed = changed == null ? List.of() : List.copyOf(changed);
   }
}
