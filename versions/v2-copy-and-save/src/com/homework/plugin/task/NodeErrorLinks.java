package com.homework.plugin.task;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NodeErrorLinks {
   static final int MAX_LINE = 10000;
   private static final Set<String> NODE = Set.of("node", "npm", "npx", "tsc");
   private static final String SOURCE = "[^\\s()'\"<>|*?]+?\\.(?:ts|mts|cts|tsx|js|mjs|cjs|jsx)";
   private static final Pattern TSC = Pattern.compile(
      "^\\s*([^\\s()'\"<>|*?]+?\\.(?:ts|mts|cts|tsx|js|mjs|cjs|jsx))\\((\\d{1,7}),(\\d{1,7})\\): (?:error|warning)"
   );
   private static final Pattern TSC_PRETTY = Pattern.compile(
      "^\\s*([^\\s()'\"<>|*?]+?\\.(?:ts|mts|cts|tsx|js|mjs|cjs|jsx)):(\\d{1,7}):(\\d{1,7}) - (?:error|warning)"
   );
   private static final Pattern FILE_URL = Pattern.compile("file://(/[^\\s()'\"<>|*?]+?\\.(?:ts|mts|cts|tsx|js|mjs|cjs|jsx)):(\\d{1,7})(?::(\\d{1,7}))?");

   private NodeErrorLinks() {
   }

   public static List<NodeErrorLinks.Link> find(String text) {
      List<NodeErrorLinks.Link> links = new ArrayList<>();
      if (text != null && !text.isEmpty() && text.length() <= 10000) {
         for (Pattern form : List.of(TSC, TSC_PRETTY)) {
            Matcher matcher = form.matcher(text);
            if (matcher.find()) {
               int end = form == TSC ? matcher.end(3) + 1 : matcher.end(3);
               links.add(
                  new NodeErrorLinks.Link(matcher.start(1), end, matcher.group(1), Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3)))
               );
               return links;
            }
         }

         Matcher url = FILE_URL.matcher(text);

         while (url.find()) {
            String path = pathOf(url.group(1));
            if (path != null) {
               int column = url.group(3) == null ? 1 : Integer.parseInt(url.group(3));
               links.add(new NodeErrorLinks.Link(url.start(), url.end(), path, Integer.parseInt(url.group(2)), column));
            }
         }

         return links;
      } else {
         return links;
      }
   }

   static String pathOf(String urlPath) {
      String path;
      try {
         path = URI.create("file://" + urlPath).getPath();
      } catch (IllegalArgumentException broken) {
         return null;
      }

      if (path == null) {
         return null;
      } else {
         return path.matches("/[A-Za-z]:/.*") ? path.substring(1) : path;
      }
   }

   public static boolean isNode(List<List<String>> steps) {
      if (steps == null) {
         return false;
      }

      for (List<String> step : steps) {
         if (!step.isEmpty() && NODE.contains(CourseCommands.programName(step.get(0)))) {
            return true;
         }
      }

      return false;
   }

   public record Link(int start, int end, String path, int line, int column) {
   }
}
