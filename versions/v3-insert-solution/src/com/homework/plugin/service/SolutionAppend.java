package com.homework.plugin.service;

import java.util.List;
import java.util.Map;

/** Chooses the solution file for the task's .py file and builds the text to append. */
final class SolutionAppend {
   private SolutionAppend() {
   }

   /** Same path, else the only file with the same name, else the only .py file; null when it is ambiguous. */
   static String choose(Map<String, String> solutions, String targetPath) {
      if (solutions.containsKey(targetPath)) {
         return solutions.get(targetPath);
      }

      String name = targetPath.substring(targetPath.lastIndexOf('/') + 1);
      List<String> sameName = solutions.keySet().stream().filter(path -> path.equals(name) || path.endsWith("/" + name)).toList();
      if (sameName.size() == 1) {
         return solutions.get(sameName.get(0));
      }

      return sameName.isEmpty() && solutions.size() == 1 ? solutions.values().iterator().next() : null;
   }

   static String block(String separator, String code) {
      String text = code.startsWith("\uFEFF") ? code.substring(1) : code;
      return "\n\n\n" + separator + "\n" + text.replace("\r\n", "\n").replace('\r', '\n').stripTrailing() + "\n";
   }
}
