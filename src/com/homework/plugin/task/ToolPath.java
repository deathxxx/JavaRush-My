package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Pattern;

public final class ToolPath {
   private ToolPath() {
   }

   public static List<String> folders(String program, String node, ToolLookup.Os os) {
      List<String> folders = new ArrayList<>();
      addParent(folders, program, os);
      if (node != null && ToolLookup.NODE_FAMILY.contains(baseName(ToolLookup.fileName(program, os)))) {
         addParent(folders, node, os);
      }

      return folders;
   }

   public static ToolPath.Variable prepend(Map<String, String> environment, List<String> folders, ToolLookup.Os os) {
      String name = pathName(environment, os);
      String present = name == null ? null : environment.get(name);
      Set<String> first = new LinkedHashSet<>();
      List<String> joined = new ArrayList<>();

      for (String folder : folders) {
         if (folder != null && !folder.isBlank() && first.add(ToolLookup.comparable(folder, os))) {
            joined.add(folder);
         }
      }

      if (present != null && !present.isEmpty()) {
         for (String entry : present.split(Pattern.quote(os.pathSeparator()), -1)) {
            String bare = entry.trim();
            if (bare.length() >= 2 && bare.startsWith("\"") && bare.endsWith("\"")) {
               bare = bare.substring(1, bare.length() - 1);
            }

            if (bare.isEmpty() || !first.contains(ToolLookup.comparable(bare, os))) {
               joined.add(entry);
            }
         }
      }

      return new ToolPath.Variable(name != null ? name : "PATH", String.join(os.pathSeparator(), joined));
   }

   public static ToolPath.Appended append(Map<String, String> environment, List<String> folders, ToolLookup.Os os) {
      String name = pathName(environment, os);
      String present = name == null ? null : environment.get(name);
      Set<String> seen = entries(present, os);
      List<String> added = new ArrayList<>();

      for (String folder : folders) {
         if (folder != null && !folder.isBlank() && seen.add(ToolLookup.comparable(folder, os))) {
            added.add(folder);
         }
      }

      if (added.isEmpty()) {
         return null;
      }

      String tail = String.join(os.pathSeparator(), added);
      String value = present == null || present.isEmpty()
         ? tail
         : (present.endsWith(os.pathSeparator()) ? present + tail : present + os.pathSeparator() + tail);
      return new ToolPath.Appended(new ToolPath.Variable(name != null ? name : "PATH", value), List.copyOf(added));
   }

   static String pathName(Map<String, String> environment, ToolLookup.Os os) {
      if (environment.containsKey("PATH")) {
         return "PATH";
      }

      if (os == ToolLookup.Os.WINDOWS) {
         for (String key : environment.keySet()) {
            if ("PATH".equalsIgnoreCase(key)) {
               return key;
            }
         }
      }

      return null;
   }

   private static void addParent(List<String> folders, String file, ToolLookup.Os os) {
      String parent = ToolLookup.parentOf(file, os);
      if (parent != null && folders.stream().noneMatch(f -> ToolLookup.comparable(f, os).equals(ToolLookup.comparable(parent, os)))) {
         folders.add(parent);
      }
   }

   private static String baseName(String fileName) {
      int dot = fileName.lastIndexOf(46);
      return dot > 0 ? fileName.substring(0, dot) : fileName;
   }

   public static boolean has(Map<String, String> environment, String folder, ToolLookup.Os os) {
      if (folder != null && !folder.isBlank()) {
         String name = pathName(environment, os);
         return entries(name == null ? null : environment.get(name), os).contains(ToolLookup.comparable(folder, os));
      } else {
         return false;
      }
   }

   public static String variable(Map<String, String> environment, String name, ToolLookup.Os os) {
      String value = environment.get(name);
      if (value == null && os == ToolLookup.Os.WINDOWS) {
         for (Entry<String, String> entry : environment.entrySet()) {
            if (name.equalsIgnoreCase(entry.getKey())) {
               return entry.getValue();
            }
         }

         return null;
      } else {
         return value;
      }
   }

   private static Set<String> entries(String path, ToolLookup.Os os) {
      Set<String> seen = new LinkedHashSet<>();
      if (path == null) {
         return seen;
      }

      for (String entry : path.split(Pattern.quote(os.pathSeparator()), -1)) {
         String bare = entry.trim();
         if (bare.length() >= 2 && bare.startsWith("\"") && bare.endsWith("\"")) {
            bare = bare.substring(1, bare.length() - 1);
         }

         if (!bare.isEmpty()) {
            seen.add(ToolLookup.comparable(bare, os));
         }
      }

      return seen;
   }

   public record Appended(ToolPath.Variable variable, List<String> added) {
   }

   public record Variable(String name, String value) {
   }
}
