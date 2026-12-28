package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PhpErrorLinks {
   public static final int DLL_NOT_FOUND = -1073741515;
   static final int MAX_LINE = 10000;
   private static final String PATH = "((?:[A-Za-z]:[\\\\/]|/|\\\\\\\\)[^\\r\\n:*?\"<>|]*?\\.(?:php|phtml|inc))";
   private static final List<Pattern> FORMS = List.of(
      Pattern.compile("in ((?:[A-Za-z]:[\\\\/]|/|\\\\\\\\)[^\\r\\n:*?\"<>|]*?\\.(?:php|phtml|inc)) on line (\\d+)"),
      Pattern.compile("in ((?:[A-Za-z]:[\\\\/]|/|\\\\\\\\)[^\\r\\n:*?\"<>|]*?\\.(?:php|phtml|inc)):(\\d+)"),
      Pattern.compile("#\\d+ ((?:[A-Za-z]:[\\\\/]|/|\\\\\\\\)[^\\r\\n:*?\"<>|]*?\\.(?:php|phtml|inc))\\((\\d+)\\)"),
      Pattern.compile("^\\s*(?:\\d+\\)\\s+)?((?:[A-Za-z]:[\\\\/]|/|\\\\\\\\)[^\\r\\n:*?\"<>|]*?\\.(?:php|phtml|inc)):(\\d+)\\s*$")
   );

   private PhpErrorLinks() {
   }

   public static List<PhpErrorLinks.Link> find(String text) {
      List<PhpErrorLinks.Link> links = new ArrayList<>();
      if (text != null && !text.isEmpty() && text.length() <= 10000) {
         List<PhpErrorLinks.Link> candidates = new ArrayList<>();

         for (Pattern form : FORMS) {
            Matcher matcher = form.matcher(text);
            int from = 0;

            while (from < text.length() && matcher.find(from)) {
               from = matcher.start() + 1;

               int line;
               try {
                  line = Integer.parseInt(matcher.group(2));
               } catch (NumberFormatException tooLong) {
                  continue;
               }

               if (line >= 1) {
                  candidates.add(new PhpErrorLinks.Link(matcher.start(1), matcher.end(2) + (form == FORMS.get(2) ? 1 : 0), matcher.group(1), line));
               }
            }
         }

         candidates.sort(Comparator.<PhpErrorLinks.Link>comparingInt(linkx -> linkx.end() - linkx.start()).thenComparingInt(PhpErrorLinks.Link::start));

         for (PhpErrorLinks.Link link : candidates) {
            if (links.stream().noneMatch(other -> link.start() < other.end() && other.start() < link.end())) {
               links.add(link);
            }
         }

         links.sort(Comparator.comparingInt(PhpErrorLinks.Link::start));
         return links;
      } else {
         return links;
      }
   }

   public static boolean vcRuntimeMissing(int exitCode, boolean windows) {
      return windows && exitCode == -1073741515;
   }

   public static boolean isPhp(List<List<String>> steps) {
      return steps != null
         && !steps.isEmpty()
         && !steps.get(steps.size() - 1).isEmpty()
         && "php".equals(CourseCommands.programName(steps.get(steps.size() - 1).get(0)));
   }

   public record Link(int start, int end, String path, int line) {
   }
}
