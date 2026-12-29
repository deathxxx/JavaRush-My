package com.homework.plugin.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Decides which task file every solution file belongs to and builds the text to append. */
final class SolutionAppend {
   private SolutionAppend() {
   }

   /**
    * Solution path -> path inside the task folder; null when the place is unclear.
    * Once at least one path matches exactly, the paths are trusted and the other files are new ones.
    * Otherwise files are matched by a unique name, and the only .py file goes to the task's own .py file.
    */
   static Map<String, String> targets(Collection<String> solution, Set<String> existing, String entryPath, String taskFolder) {
      Map<String, String> normalized = new LinkedHashMap<>();
      solution.forEach(path -> normalized.put(path, insideTask(path, taskFolder)));
      boolean trusted = normalized.values().stream().anyMatch(existing::contains);
      boolean onlyPython = solution.stream().filter(path -> path.endsWith(".py")).count() == 1L;
      Map<String, String> result = new LinkedHashMap<>();
      Set<String> taken = new HashSet<>();

      for (Map.Entry<String, String> entry : normalized.entrySet()) {
         String path = entry.getValue();
         String target;
         if (!isSafe(path)) {
            target = null;
         } else if (trusted) {
            target = path;
         } else {
            List<String> sameName = existing.stream().filter(candidate -> name(candidate).equals(name(path))).toList();
            boolean unique = normalized.values().stream().filter(other -> name(other).equals(name(path))).count() == 1L;
            target = sameName.size() == 1 && unique ? sameName.get(0) : sameName.isEmpty() && onlyPython && path.endsWith(".py") ? entryPath : null;
         }

         result.put(entry.getKey(), target != null && taken.add(target) ? target : null);
      }

      return result;
   }

   /**
    * New content of the file: the old text commented out, the separator and the solution.
    * Null when nothing changes. Files without comment syntax keep the old text as it is.
    */
   static String merge(String path, String separator, String current, String code) {
      String text = normalize(code);
      if (current.isBlank()) {
         return text;
      }

      CommentStyle style = CommentStyle.of(path);
      String block = (style == null ? separator : style.separator(separator)) + "\n" + text;
      String tail = current.stripTrailing();
      if (tail.equals(text.stripTrailing())) {
         return null;
      }

      if (tail.endsWith(block.stripTrailing())) {
         // Inserted earlier; the text above it may still be live code.
         String before = tail.substring(0, tail.length() - block.stripTrailing().length());
         return style == null || style.isCommented(before) ? null : style.comment(before.stripTrailing() + "\n") + "\n\n\n" + block;
      }

      return (style == null ? current : style.comment(current)) + "\n\n\n" + block;
   }

   static String normalize(String code) {
      String text = code.startsWith("\uFEFF") ? code.substring(1) : code;
      return text.replace("\r\n", "\n").replace('\r', '\n').stripTrailing() + "\n";
   }

   private static String insideTask(String path, String taskFolder) {
      String marker = taskFolder + "/";
      int at = path.startsWith(marker) ? 0 : path.indexOf("/" + marker);
      return at < 0 ? path : path.substring(path.startsWith(marker) ? marker.length() : at + 1 + marker.length());
   }

   private static boolean isSafe(String path) {
      for (String part : path.split("/", -1)) {
         if (part.isBlank() || part.equals(".") || part.equals("..") || part.contains("\\") || part.contains(":")) {
            return false;
         }
      }

      return true;
   }

   private static String name(String path) {
      return path.substring(path.lastIndexOf('/') + 1);
   }
}
