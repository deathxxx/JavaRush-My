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

   /** Text to append, or null when the file already ends with this solution. */
   static String addition(String separator, String current, String code) {
      String text = normalize(code);
      if (current.isBlank()) {
         return text;
      }

      String block = separator + "\n" + text;
      String tail = current.stripTrailing();
      return tail.endsWith(block.stripTrailing()) || tail.equals(text.stripTrailing()) ? null : "\n\n\n" + block;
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
