package com.homework.plugin.task;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Course2026Folders {
   public static final String LIST_KEY = "project.view.level";
   public static final String TOOLTIP_KEY = "project.view.level.tooltip";
   private static final Pattern LEVEL_FOLDER = Pattern.compile("level(\\d{1,9})");
   private static final Pattern NODE_NAME_SEPARATOR = Pattern.compile("[./\\\\]");
   private static final AtomicReference<Course2026Folders.Snapshot> CURRENT = new AtomicReference<>();

   private Course2026Folders() {
   }

   public static Course2026Folders.Snapshot of(Course2026Modules modules, String srcRoot) {
      if (modules != null && srcRoot != null && !srcRoot.isBlank()) {
         Map<Integer, Course2026Folders.Label> labels = new HashMap<>();

         for (Course2026Modules.Module module : modules.modules()) {
            String title = module.quest() == null ? null : module.quest().getTitle();

            for (Entry<Integer, Integer> level : module.levels().entrySet()) {
               labels.put(level.getKey(), new Course2026Folders.Label(module.number(), level.getValue(), title));
            }
         }

         return new Course2026Folders.Snapshot(normalized(srcRoot), List.of(modules.coursePrefix().split("\\.")), Map.copyOf(labels));
      } else {
         return null;
      }
   }

   public static Course2026Folders.Label labelFor(Course2026Folders.Snapshot snapshot, String directoryPath, String nodeName) {
      if (snapshot != null && directoryPath != null) {
         String path = normalized(directoryPath);
         String root = snapshot.srcRoot() + "/";
         if (!path.regionMatches(true, 0, root, 0, root.length())) {
            return null;
         }

         String[] relative = path.substring(root.length()).split("/");
         List<String> prefix = snapshot.coursePrefix();
         if (relative.length <= prefix.size()) {
            return null;
         }

         for (int i = 0; i < prefix.size(); i++) {
            if (!relative[i].equalsIgnoreCase(prefix.get(i))) {
               return null;
            }
         }

         Matcher level = LEVEL_FOLDER.matcher(relative[prefix.size()].toLowerCase(Locale.ROOT));
         if (!level.matches()) {
            return null;
         } else {
            return relative.length - shownSegments(nodeName) > prefix.size() ? null : snapshot.byCourseLevel().get(Integer.parseInt(level.group(1)));
         }
      } else {
         return null;
      }
   }

   static int shownSegments(String nodeName) {
      if (nodeName != null && !nodeName.isBlank()) {
         int parts = 0;

         for (String part : NODE_NAME_SEPARATOR.split(nodeName.trim())) {
            if (!part.isBlank()) {
               parts++;
            }
         }

         return Math.max(1, parts);
      } else {
         return 1;
      }
   }

   public static String listText(Course2026Folders.Label label, String pattern) {
      return String.format(Locale.ROOT, pattern, label.module(), label.level());
   }

   public static String tooltipText(Course2026Folders.Label label, String pattern) {
      return label.moduleTitle() != null && !label.moduleTitle().isBlank() ? String.format(Locale.ROOT, pattern, label.moduleTitle(), label.level()) : null;
   }

   public static String joined(String existing, String ours) {
      return existing != null && !existing.isBlank() ? existing + " · " + ours : ours;
   }

   public static Course2026Folders.Snapshot current() {
      return CURRENT.get();
   }

   public static boolean publish(Course2026Folders.Snapshot next) {
      return !Objects.equals(CURRENT.getAndSet(next), next);
   }

   public static void republish(TaskTree tree, CourseStatusIndex index, String srcRoot, Runnable refreshProjectView) {
      if (publish(of(Course2026Modules.match(tree, index), srcRoot))) {
         refreshProjectView.run();
      }
   }

   private static String normalized(String path) {
      String unified = path.replace('\\', '/');

      while (unified.length() > 1 && unified.endsWith("/")) {
         unified = unified.substring(0, unified.length() - 1);
      }

      return unified;
   }

   public record Label(int module, int level, String moduleTitle) {
   }

   public record Snapshot(String srcRoot, List<String> coursePrefix, Map<Integer, Course2026Folders.Label> byCourseLevel) {
   }
}
