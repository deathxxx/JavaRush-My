package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class GradleRecency {
   private static final Comparator<String> TAIL = Comparator.reverseOrder();

   private GradleRecency() {
   }

   public static GradleRecency.Touch touch(List<String> recent, String current, int keep, Set<String> linked, Set<String> linking) {
      return touch(recent, current, keep, linked, linking, Set.of());
   }

   public static GradleRecency.Touch touch(List<String> recent, String current, int keep, Set<String> linked, Set<String> linking, Set<String> stuck) {
      Set<String> failedToUnlink = GradleExclusions.orEmpty(stuck);
      List<String> before = recent == null ? List.of() : recent;
      if (!Java2026Gradle.autoManagedFolder(current)) {
         return new GradleRecency.Touch(before.stream().filter(p -> p != null).toList(), Set.of());
      }

      Set<String> on = GradleExclusions.orEmpty(linked);
      Set<String> going = GradleExclusions.orEmpty(linking);
      LinkedHashSet<String> order = new LinkedHashSet<>();
      order.add(current);

      for (String folder : before) {
         if (Java2026Gradle.autoManagedFolder(folder) && (on.contains(folder) || going.contains(folder))) {
            order.add(folder);
         }
      }

      TreeSet<String> tail = new TreeSet<>(TAIL);

      for (Set<String> source : List.of(on, going)) {
         for (String folder : source) {
            if (Java2026Gradle.autoManagedFolder(folder) && !order.contains(folder)) {
               tail.add(folder);
            }
         }
      }

      order.addAll(tail);
      int slots = Math.max(1, keep);
      List<String> kept = new ArrayList<>();
      Set<String> unlink = new TreeSet<>();
      int position = 0;

      for (String folder : order) {
         if (position >= slots && !going.contains(folder) && !failedToUnlink.contains(folder)) {
            unlink.add(folder);
         } else {
            kept.add(folder);
         }

         position++;
      }

      return new GradleRecency.Touch(kept, unlink);
   }

   public static List<String> linkedByStudent(List<String> recent, String folder) {
      List<String> before = recent == null ? List.of() : recent.stream().filter(p -> p != null).toList();
      if (!Java2026Gradle.autoManagedFolder(folder)) {
         return before;
      }

      LinkedHashSet<String> order = new LinkedHashSet<>();
      order.add(folder);
      order.addAll(before);
      return List.copyOf(order);
   }

   public record Touch(List<String> recent, Set<String> unlink) {
      public Touch {
         recent = recent == null ? List.of() : List.copyOf(recent);
         unlink = unlink == null ? Set.of() : Collections.unmodifiableSet(new TreeSet<>(unlink));
      }
   }
}
