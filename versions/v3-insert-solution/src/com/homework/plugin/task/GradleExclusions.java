package com.homework.plugin.task;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

public final class GradleExclusions {
   private GradleExclusions() {
   }

   public static GradleExclusions.Plan plan(
      Set<String> managedGradleFolders, Set<String> foldersWithOwnModule, Set<String> excluded, Set<String> excludedByUs, boolean autoLinkEnabled
   ) {
      Set<String> managed = orEmpty(managedGradleFolders);
      Set<String> withModule = orEmpty(foldersWithOwnModule);
      Set<String> already = orEmpty(excluded);
      Set<String> ours = orEmpty(excludedByUs);
      Set<String> exclude = new TreeSet<>();
      Set<String> unexclude = new TreeSet<>();
      Set<String> oursAfter = new TreeSet<>();

      for (String folder : already) {
         if (ours.contains(folder) && Java2026Gradle.autoManagedFolder(folder)) {
            if (!autoLinkEnabled || withModule.contains(folder) || !managed.contains(folder)) {
               unexclude.add(folder);
            }

            oursAfter.add(folder);
         }
      }

      if (autoLinkEnabled) {
         for (String folder : managed) {
            if (Java2026Gradle.autoManagedFolder(folder) && !withModule.contains(folder) && !already.contains(folder)) {
               exclude.add(folder);
            }
         }
      }

      oursAfter.addAll(exclude);
      return new GradleExclusions.Plan(exclude, unexclude, oursAfter);
   }

   public static Set<String> whileWriting(GradleExclusions.Plan plan) {
      if (plan == null) {
         return Set.of();
      }

      Set<String> ours = new TreeSet<>(plan.excludedByUs());
      ours.addAll(plan.unexclude());
      return Collections.unmodifiableSet(ours);
   }

   public static GradleExclusions.Edits edits(String entryRoot, Collection<String> excludedInEntry, Set<String> exclude, Set<String> unexclude) {
      Set<String> present = excludedInEntry == null ? Set.of() : new TreeSet<>(excludedInEntry);
      Set<String> add = new TreeSet<>();
      Set<String> remove = new TreeSet<>();
      if (entryRoot != null && !entryRoot.isEmpty()) {
         String root = entryRoot.endsWith("/") ? entryRoot : entryRoot + "/";

         for (String folder : orEmpty(exclude)) {
            if (folder.startsWith(root) && folder.length() > root.length() && !present.contains(folder)) {
               add.add(folder);
            }
         }
      }

      for (String folder : orEmpty(unexclude)) {
         if (present.contains(folder)) {
            remove.add(folder);
         }
      }

      return new GradleExclusions.Edits(add, remove);
   }

   static <T> Set<T> orEmpty(Set<T> set) {
      return set == null ? Set.of() : set;
   }

   private static Set<String> sorted(Set<String> set) {
      return set == null ? Set.of() : Collections.unmodifiableSet(new TreeSet<>(set));
   }

   public record Edits(Set<String> add, Set<String> remove) {
      public Edits {
         add = GradleExclusions.sorted(add);
         remove = GradleExclusions.sorted(remove);
      }
   }

   public record Plan(Set<String> exclude, Set<String> unexclude, Set<String> excludedByUs) {
      public static final GradleExclusions.Plan NOTHING = new GradleExclusions.Plan(Set.of(), Set.of(), Set.of());

      public Plan {
         exclude = GradleExclusions.sorted(exclude);
         unexclude = GradleExclusions.sorted(unexclude);
         excludedByUs = GradleExclusions.sorted(excludedByUs);
      }

      public boolean isEmpty() {
         return this.exclude.isEmpty() && this.unexclude.isEmpty();
      }
   }
}
