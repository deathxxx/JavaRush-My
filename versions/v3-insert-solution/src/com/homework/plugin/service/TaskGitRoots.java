package com.homework.plugin.service;

import com.homework.plugin.task.PartKey;
import com.homework.plugin.task.TaskProfile;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.task.TaskProfileTable;
import com.homework.plugin.task.TaskProfiles;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public final class TaskGitRoots {
   public static final String GIT = "Git";
   public static final String DOT_GIT = ".git";
   public static final String OURS_KEY = "com.homework.plugin.taskGitRoots";
   private static final Pattern TASK_FOLDER = Pattern.compile("[^/.]+(/[^/.]+)*/level[0-9]+/(task[0-9]+|project)");

   private TaskGitRoots() {
   }

   public static String fromSrc(String src, String folder) {
      String base = CourseVcsSettings.normalize(src);
      String path = CourseVcsSettings.normalize(folder);
      return base != null
            && path != null
            && path.length() > base.length() + 1
            && path.charAt(base.length()) == '/'
            && path.regionMatches(true, 0, base, 0, base.length())
         ? path.substring(base.length() + 1)
         : null;
   }

   public static String folderOfKey(String key) {
      return key != null && !key.isBlank() ? PartKey.withoutSuffix(key.trim()).replace('.', '/') : null;
   }

   public static boolean wantsRoot(TaskProfileTable table, TaskProfiles.Switches switches, String fromSrc) {
      return fromSrc != null && TASK_FOLDER.matcher(fromSrc).matches()
         ? TaskProfiles.forKey(table, fromSrc.replace('/', '.'), switches).gitRoot() == TaskProfile.GitRoot.TASK_FOLDER
         : false;
   }

   public static TaskGitRoots.Folder check(Path src, String fromSrc, TaskProfileTable table, TaskProfiles.Switches switches, Predicate<Path> exists) {
      if (!wantsRoot(table, switches, fromSrc)) {
         return new TaskGitRoots.Folder(fromSrc, false);
      }

      try {
         return new TaskGitRoots.Folder(fromSrc, exists.test(src.resolve(fromSrc).resolve(".git")));
      } catch (InvalidPathException e) {
         return new TaskGitRoots.Folder(fromSrc, false);
      }
   }

   public static boolean keepsRoot(String courseRoot, String folder, TaskProfileTable table, TaskProfiles.Switches switches, Predicate<Path> exists) {
      if (courseRoot == null) {
         return false;
      }

      String src = courseRoot + "/src";
      String relative = fromSrc(src, folder);
      if (relative == null) {
         return false;
      }

      try {
         return check(Path.of(src), relative, table, switches, exists).wanted();
      } catch (InvalidPathException e) {
         return false;
      }
   }

   public static TaskGitRoots.Watch watch(
      Path src,
      String currentTaskKey,
      Collection<TaskGitRoots.Folder> checked,
      TaskProfileTable table,
      TaskProfiles.Switches switches,
      Predicate<Path> exists,
      boolean ignoreCase
   ) {
      String folder = folderOfKey(currentTaskKey);
      if (!wantsRoot(table, switches, folder)) {
         return TaskGitRoots.Watch.NONE;
      }

      String wanted = key(folder, ignoreCase);

      for (TaskGitRoots.Folder seen : checked) {
         if (key(seen.fromSrc(), ignoreCase).equals(wanted)) {
            return seen.wanted() ? TaskGitRoots.Watch.NONE : TaskGitRoots.Watch.WAIT;
         }
      }

      return check(src, folder, table, switches, exists).wanted() ? TaskGitRoots.Watch.SYNC : TaskGitRoots.Watch.WAIT;
   }

   public static TaskGitRoots.Watch watchOnThisMachine(String src, String currentTaskKey, Collection<TaskGitRoots.Folder> checked, boolean ignoreCase) {
      return watch(Path.of(src), currentTaskKey, checked, TaskProfileRows.TABLE, TaskProfiles.Switches.read(), x$0 -> Files.exists(x$0), ignoreCase);
   }

   public static List<TaskGitRoots.Folder> foldersToCheck(
      Path src,
      TaskGitRoots.Occasion occasion,
      Collection<String> ours,
      Collection<String> hints,
      Supplier<String> currentTaskKey,
      TaskProfileTable table,
      TaskProfiles.Switches switches,
      Predicate<Path> exists
   ) {
      List<String> all = new ArrayList<>(hints == null ? List.of() : hints);
      if (occasion.withCurrentTask()) {
         String current = folderOfKey(currentTaskKey.get());
         if (current != null) {
            all.add(current);
         }
      }

      List<TaskGitRoots.Folder> checked = new ArrayList<>();

      for (String folder : candidates(ours, all)) {
         checked.add(check(src, folder, table, switches, exists));
      }

      return List.copyOf(checked);
   }

   public static List<TaskGitRoots.Folder> foldersOnThisMachine(
      String src, TaskGitRoots.Occasion occasion, Collection<String> ours, Collection<String> hints, Supplier<String> currentTaskKey
   ) {
      return foldersToCheck(Path.of(src), occasion, ours, hints, currentTaskKey, TaskProfileRows.TABLE, TaskProfiles.Switches.read(), x$0 -> Files.exists(x$0));
   }

   public static List<String> candidates(Collection<String> ours, Collection<String> hints) {
      Set<String> all = new LinkedHashSet<>();

      for (Collection<String> part : List.of(ours, hints)) {
         for (String folder : part) {
            if (folder != null && !folder.isBlank()) {
               all.add(folder);
            }
         }
      }

      return List.copyOf(all);
   }

   public static boolean worthApplying(Collection<String> ours, Collection<TaskGitRoots.Folder> checked) {
      if (!ours.isEmpty()) {
         return true;
      }

      for (TaskGitRoots.Folder folder : checked) {
         if (folder.wanted()) {
            return true;
         }
      }

      return false;
   }

   public static <M> TaskGitRoots.Plan<M> plan(
      String src,
      TaskGitRoots.Occasion occasion,
      List<M> mappings,
      Function<M, String> directoryOf,
      Function<M, String> vcsOf,
      List<String> ours,
      Collection<TaskGitRoots.Folder> checked,
      boolean gitAvailable,
      boolean ignoreCase
   ) {
      Map<String, TaskGitRoots.Folder> facts = new HashMap<>();

      for (TaskGitRoots.Folder folder : checked) {
         facts.putIfAbsent(key(folder.fromSrc(), ignoreCase), folder);
      }

      List<String> nextOurs = new ArrayList<>();
      Set<String> oursKeys = new LinkedHashSet<>();
      List<String> added = new ArrayList<>();
      List<M> removed = new ArrayList<>();

      for (String own : candidates(ours, List.of())) {
         if (oursKeys.add(key(own, ignoreCase))) {
            TaskGitRoots.Folder fact = facts.get(key(own, ignoreCase));
            String directory = src + "/" + own;
            List<M> same = sameFolder(mappings, directoryOf, directory, ignoreCase);
            if (fact == null) {
               nextOurs.add(own);
            } else if (same.isEmpty()) {
               if (fact.wanted() && gitAvailable) {
                  if (occasion.restoresOurs()) {
                     added.add(directory);
                  }

                  nextOurs.add(own);
               }
            } else if (same.stream().allMatch(mappingx -> "Git".equals(vcsOf.apply((M)mappingx)))) {
               if (fact.wanted()) {
                  nextOurs.add(own);
               } else {
                  removed.addAll(same);
               }
            }
         }
      }

      for (TaskGitRoots.Folder folder : checked) {
         String fromSrc = folder.fromSrc();
         if (folder.wanted() && gitAvailable && !oursKeys.contains(key(fromSrc, ignoreCase))) {
            String directory = src + "/" + fromSrc;
            if (sameFolder(mappings, directoryOf, directory, ignoreCase).isEmpty() && !added.contains(directory)) {
               added.add(directory);
               nextOurs.add(fromSrc);
               oursKeys.add(key(fromSrc, ignoreCase));
            }
         }
      }

      List<M> kept = new ArrayList<>();

      for (M mapping : mappings) {
         if (!containsSame(removed, mapping)) {
            kept.add(mapping);
         }
      }

      return new TaskGitRoots.Plan<>(List.copyOf(kept), List.copyOf(added), List.copyOf(removed), List.copyOf(nextOurs), !nextOurs.equals(ours));
   }

   public static boolean mayMatter(String path, boolean structural) {
      return path != null && (structural || path.endsWith("/.git"));
   }

   public static TaskGitRoots.VfsReaction reactionTo(String src, List<TaskGitRoots.VfsChange> changes) {
      Set<String> folders = new LinkedHashSet<>();
      boolean touches = false;

      for (TaskGitRoots.VfsChange change : changes) {
         String folder = dotGitFolder(src, change.path());
         if (folder != null) {
            folders.add(folder);
         } else if (change.structural() && touchesTaskFolders(src, change.path())) {
            touches = true;
         }
      }

      return new TaskGitRoots.VfsReaction(List.copyOf(folders), touches);
   }

   public static String dotGitFolder(String src, String path) {
      return path != null && (path.endsWith("/.git") || path.endsWith("\\.git")) ? fromSrc(src, path.substring(0, path.length() - ".git".length() - 1)) : null;
   }

   public static boolean touchesTaskFolders(String src, String path) {
      String base = CourseVcsSettings.normalize(src);
      String changed = CourseVcsSettings.normalize(path);
      if (base != null && changed != null) {
         String baseLower = base.toLowerCase(Locale.ROOT);
         String changedLower = changed.toLowerCase(Locale.ROOT);
         if (!baseLower.equals(changedLower) && !baseLower.startsWith(changedLower + "/")) {
            if (!changedLower.startsWith(baseLower + "/")) {
               return false;
            }

            for (String segment : changed.substring(base.length() + 1).split("/")) {
               if (".git".equals(segment)) {
                  return false;
               }
            }

            return true;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private static String key(String fromSrc, boolean ignoreCase) {
      String normalized = fromSrc.replace('\\', '/');
      return ignoreCase ? normalized.toLowerCase(Locale.ROOT) : normalized;
   }

   private static <M> List<M> sameFolder(List<M> mappings, Function<M, String> directoryOf, String directory, boolean ignoreCase) {
      String wanted = CourseVcsSettings.normalize(directory);
      List<M> same = new ArrayList<>();
      if (wanted == null) {
         return same;
      }

      for (M mapping : mappings) {
         String path = CourseVcsSettings.normalize(directoryOf.apply(mapping));
         if (path != null && (ignoreCase ? path.equalsIgnoreCase(wanted) : path.equals(wanted))) {
            same.add(mapping);
         }
      }

      return same;
   }

   private static <M> boolean containsSame(List<M> list, M item) {
      for (M element : list) {
         if (element == item) {
            return true;
         }
      }

      return false;
   }

   public record Folder(String fromSrc, boolean wanted) {
   }

   public enum Occasion {
      PROJECT_OPENED("project opened"),
      TASK_ON_DISK("task files on disk"),
      FILES_CHANGED("files changed"),
      CURRENT_TASK("current task check");

      private final String reason;

      Occasion(String reason) {
         this.reason = reason;
      }

      public String reason() {
         return this.reason;
      }

      public boolean withCurrentTask() {
         return this == PROJECT_OPENED;
      }

      public boolean restoresOurs() {
         return this == PROJECT_OPENED || this == TASK_ON_DISK;
      }
   }

   public record Plan<M>(List<M> kept, List<String> added, List<M> removed, List<String> ours, boolean oursChanged) {
      public boolean mappingsChanged() {
         return !this.added.isEmpty() || !this.removed.isEmpty();
      }
   }

   public record VfsChange(String path, boolean structural) {
   }

   public record VfsReaction(List<String> folders, boolean touchesFolders) {
      public boolean any() {
         return !this.folders.isEmpty() || this.touchesFolders;
      }
   }

   public enum Watch {
      NONE,
      WAIT,
      SYNC;

      public boolean keepsWatching() {
         return this == WAIT;
      }

      public boolean syncs() {
         return this == SYNC;
      }
   }
}
