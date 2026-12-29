package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class UncoveredQuests {
   public static final int MAX_PROBES = 3;

   private UncoveredQuests() {
   }

   public static List<String> probeKeys(TaskTree tree, Collection<String> coveredKeys) {
      if (tree != null && tree.getQuestList() != null) {
         Set<String> covered = coveredKeys == null ? Set.of() : new HashSet<>(coveredKeys);
         Map<Object, String> representatives = new LinkedHashMap<>();

         for (Quest quest : tree.getQuestList()) {
            if (quest != null && quest.getLevels() != null) {
               for (Level level : quest.getLevels()) {
                  if (level != null && level.getTasks() != null) {
                     for (Task task : level.getTasks()) {
                        if (task != null && task.getKey() != null && !covered.contains(task.getKey())) {
                           representatives.putIfAbsent(NodeIdentity.ofQuest(quest), task.getKey());
                        }
                     }
                  }
               }
            }
         }

         List<String> probes = new ArrayList<>(representatives.values());
         return probes.size() <= 3 ? probes : probes.subList(0, 3);
      } else {
         return List.of();
      }
   }
}
