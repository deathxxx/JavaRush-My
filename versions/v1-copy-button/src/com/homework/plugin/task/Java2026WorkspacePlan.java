package com.homework.plugin.task;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public final class Java2026WorkspacePlan {
   public static final long SETTLE_DELAY_MILLIS = 5000L;

   private Java2026WorkspacePlan() {
   }

   public static Java2026WorkspacePlan.Plan plan(Java2026WorkspacePlan.Snapshot s) {
      return s == null ? Java2026WorkspacePlan.Plan.NOTHING : plan(s, s.unlinkFailedThisRun());
   }

   private static Java2026WorkspacePlan.Plan plan(Java2026WorkspacePlan.Snapshot s, Set<String> unlinkFailedThisRun) {
      if (!s.courseProject()) {
         return Java2026WorkspacePlan.Plan.NOTHING;
      }

      String src = s.srcPath();
      boolean layWrapper = Java2026Gradle.laysWrapper(s.currentKey(), s.courseProject(), s.namesInCurrentFolder());
      String current = Java2026Gradle.pathFromSrc(src, s.currentFolder());
      boolean recognized = current != null && Objects.equals(Java2026Gradle.keyOfFolder(current), s.currentKey());
      Set<String> linked = fromSrc(src, s.linked());
      Set<String> linking = fromSrc(src, s.linking());
      Set<String> withModule = fromSrc(src, s.foldersWithOwnModule());
      Set<String> ranHere = fromSrc(src, s.linkedThisRun());
      Set<String> stalled = fromSrc(src, s.stalledThisRun());
      Set<String> unlinkFailed = fromSrc(src, unlinkFailedThisRun);
      Set<String> withData = knownGradleData(s.linked(), s.withGradleData());
      boolean hasData = withData == null || fromSrc(src, withData).contains(current);
      boolean platformResyncs = s.withGradleData() != null && withData == null;
      Set<String> refused = GradleExclusions.orEmpty(s.refused());
      boolean drives = layWrapper && recognized && s.stillCurrent() && s.gradleSupport() && s.autoLinkEnabled() && !refused.contains(current);
      boolean isLinked = linked.contains(current);
      boolean isLinking = linking.contains(current);
      boolean wantsLink = drives && s.trusted() && !isLinked && !isLinking && !stalled.contains(current);
      boolean healthy = withModule.contains(current) && hasData;
      boolean wantsRelink = drives
         && s.trusted()
         && isLinked
         && !isLinking
         && !healthy
         && !ranHere.contains(current)
         && !unlinkFailed.contains(current)
         && !platformResyncs;
      boolean wantsTrust = drives && !s.trusted() && !isLinked && !isLinking && !s.trustAskedThisRun();
      boolean quiet = GradleExclusions.orEmpty(s.linking()).isEmpty();
      boolean link = wantsLink && s.settled() && quiet;
      boolean relink = wantsRelink && s.settled() && quiet;
      boolean askTrust = wantsTrust && s.settled();
      boolean settleLater = !s.settled() && (wantsLink || wantsRelink || wantsTrust);
      List<String> recent = null;
      Set<String> unlink = Set.of();
      if (drives && s.trusted() && (isLinked || isLinking || link)) {
         GradleRecency.Touch touch = GradleRecency.touch(s.recent(), current, 3, linked, linking, unlinkFailed);
         recent = touch.recent();
         unlink = touch.unlink();
      }

      if (relink) {
         Set<String> withCurrent = new TreeSet<>(unlink);
         withCurrent.add(current);
         unlink = withCurrent;
      }

      Set<String> withModuleAfter = new HashSet<>(withModule);
      withModuleAfter.removeAll(unlink);
      Set<String> ours = new TreeSet<>();
      Set<String> oursOrUnexcluded = new HashSet<>(fromSrc(src, s.unexcludedThisRun()));

      for (String folder : GradleExclusions.orEmpty(s.excludedByUs())) {
         if (folder != null) {
            oursOrUnexcluded.add(folder);
         }
      }

      for (String folder : oursOrUnexcluded) {
         if (Java2026Gradle.autoManagedFolder(folder)) {
            ours.add(folder);
         }
      }

      GradleExclusions.Plan exclusions = GradleExclusions.plan(
         fromSrc(src, s.managedGradleFolders()), withModuleAfter, fromSrc(src, s.excluded()), ours, s.autoLinkEnabled()
      );
      boolean oursChanged = src != null && !src.isEmpty() && !exclusions.excludedByUs().equals(storedOrEmpty(s.excludedByUs()));
      List<String> excludedByUs = oursChanged ? List.copyOf(exclusions.excludedByUs()) : null;
      List<String> whileWriting = src != null && !src.isEmpty() && !exclusions.exclude().isEmpty()
         ? List.copyOf(GradleExclusions.whileWriting(exclusions))
         : null;
      return new Java2026WorkspacePlan.Plan(
         layWrapper,
         link,
         relink,
         askTrust,
         settleLater,
         underSrc(src, unlink),
         recent,
         underSrc(src, exclusions.exclude()),
         underSrc(src, exclusions.unexclude()),
         excludedByUs,
         whileWriting
      );
   }

   public static Java2026WorkspacePlan.Plan afterUnlink(Java2026WorkspacePlan.Snapshot s, Set<String> failed) {
      if (s == null) {
         return Java2026WorkspacePlan.Plan.NOTHING;
      }

      Set<String> all = new HashSet<>(GradleExclusions.orEmpty(s.unlinkFailedThisRun()));
      all.addAll(GradleExclusions.orEmpty(failed));
      return plan(s, all);
   }

   public static Set<String> knownGradleData(Set<String> linked, Set<String> withGradleData) {
      if (withGradleData == null) {
         return null;
      }

      for (String folder : GradleExclusions.orEmpty(linked)) {
         if (folder != null && withGradleData.contains(folder.replace('\\', '/'))) {
            return withGradleData;
         }
      }

      return null;
   }

   public static boolean isCurrent(String taskKey, String currentTaskKey) {
      return taskKey != null && taskKey.equals(currentTaskKey);
   }

   public static boolean settled(boolean latestOpening, boolean stillCurrent, long currentForMillis) {
      return latestOpening && stillCurrent && currentForMillis >= 5000L;
   }

   public static List<String> refusals(List<String> refused, String folder, boolean refuse) {
      Set<String> after = new TreeSet<>();
      if (refused != null) {
         for (String path : refused) {
            if (Java2026Gradle.autoManagedFolder(path)) {
               after.add(path);
            }
         }
      }

      if (Java2026Gradle.autoManagedFolder(folder)) {
         if (refuse) {
            after.add(folder);
         } else {
            after.remove(folder);
         }
      }

      return List.copyOf(after);
   }

   private static Set<String> fromSrc(String src, Collection<String> paths) {
      Set<String> relative = new HashSet<>();
      if (paths != null) {
         for (String path : paths) {
            String folder = Java2026Gradle.pathFromSrc(src, path);
            if (folder != null) {
               relative.add(folder);
            }
         }
      }

      return relative;
   }

   private static Set<String> underSrc(String src, Set<String> relative) {
      if (relative.isEmpty()) {
         return Set.of();
      }

      Set<String> absolute = new TreeSet<>();
      String root = src.endsWith("/") ? src : src + "/";

      for (String folder : relative) {
         absolute.add(root + folder);
      }

      return absolute;
   }

   private static Set<String> sorted(Set<String> set) {
      return set == null ? Set.of() : Collections.unmodifiableSet(new TreeSet<>(set));
   }

   private static Set<String> storedOrEmpty(Set<String> stored) {
      Set<String> clean = new HashSet<>();

      for (String folder : GradleExclusions.orEmpty(stored)) {
         if (folder != null) {
            clean.add(folder);
         }
      }

      return clean;
   }

   public record Plan(
      boolean layWrapper,
      boolean link,
      boolean relink,
      boolean askTrust,
      boolean settleLater,
      Set<String> unlink,
      List<String> recent,
      Set<String> exclude,
      Set<String> unexclude,
      List<String> excludedByUs,
      List<String> excludedByUsWhileWriting
   ) {
      public static final Java2026WorkspacePlan.Plan NOTHING = new Java2026WorkspacePlan.Plan(
         false, false, false, false, false, Set.of(), null, Set.of(), Set.of(), null, null
      );

      public Plan {
         unlink = Java2026WorkspacePlan.sorted(unlink);
         recent = recent == null ? null : List.copyOf(recent);
         exclude = Java2026WorkspacePlan.sorted(exclude);
         unexclude = Java2026WorkspacePlan.sorted(unexclude);
         excludedByUs = excludedByUs == null ? null : List.copyOf(new TreeSet<>(excludedByUs));
         excludedByUsWhileWriting = excludedByUsWhileWriting == null ? null : List.copyOf(new TreeSet<>(excludedByUsWhileWriting));
      }

      public boolean writesModel() {
         return !this.exclude.isEmpty() || !this.unexclude.isEmpty();
      }
   }

   public record Snapshot(
      boolean courseProject,
      boolean autoLinkEnabled,
      boolean gradleSupport,
      boolean trusted,
      String srcPath,
      String currentKey,
      String currentFolder,
      Collection<String> namesInCurrentFolder,
      boolean stillCurrent,
      boolean settled,
      Set<String> linked,
      Set<String> linking,
      Set<String> foldersWithOwnModule,
      Set<String> excluded,
      Set<String> excludedByUs,
      Set<String> managedGradleFolders,
      List<String> recent,
      Set<String> refused,
      Set<String> linkedThisRun,
      Set<String> stalledThisRun,
      boolean trustAskedThisRun,
      Set<String> unlinkFailedThisRun,
      Set<String> withGradleData,
      Set<String> unexcludedThisRun
   ) {
      public Snapshot(
         boolean courseProject,
         boolean autoLinkEnabled,
         boolean gradleSupport,
         boolean trusted,
         String srcPath,
         String currentKey,
         String currentFolder,
         Collection<String> namesInCurrentFolder,
         boolean stillCurrent,
         boolean settled,
         Set<String> linked,
         Set<String> linking,
         Set<String> foldersWithOwnModule,
         Set<String> excluded,
         Set<String> excludedByUs,
         Set<String> managedGradleFolders,
         List<String> recent,
         Set<String> refused,
         Set<String> linkedThisRun,
         Set<String> stalledThisRun,
         boolean trustAskedThisRun
      ) {
         this(
            courseProject,
            autoLinkEnabled,
            gradleSupport,
            trusted,
            srcPath,
            currentKey,
            currentFolder,
            namesInCurrentFolder,
            stillCurrent,
            settled,
            linked,
            linking,
            foldersWithOwnModule,
            excluded,
            excludedByUs,
            managedGradleFolders,
            recent,
            refused,
            linkedThisRun,
            stalledThisRun,
            trustAskedThisRun,
            Set.of(),
            null,
            Set.of()
         );
      }
   }
}
