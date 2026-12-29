package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ToolVersions {
   private static final Pattern VERSION = Pattern.compile("(\\d{1,6})\\.(\\d{1,6})(?:\\.(\\d{1,6}))?");

   private ToolVersions() {
   }

   public static TaskProfile.ToolNeed versioned(TaskProfile row) {
      for (TaskProfile.ToolNeed need : row.tools()) {
         if (need.versioned()) {
            return need;
         }
      }

      return null;
   }

   public static String shown(String output) {
      if (output == null) {
         return null;
      }

      Matcher matcher = VERSION.matcher(output);
      return matcher.find() ? matcher.group() : null;
   }

   public static ToolVersions.Verdict verdict(TaskProfile.ToolNeed need, String output) {
      if (need != null && need.versioned()) {
         String found = shown(output);
         if (found == null) {
            return ToolVersions.Verdict.UNKNOWN;
         } else {
            List<Integer> version = parts(found);
            if (belowMinimum(version, need.minVersions())) {
               return ToolVersions.Verdict.TOO_OLD;
            } else {
               return need.courseVersion() != null && compare(version, parts(need.courseVersion())) < 0
                  ? ToolVersions.Verdict.OLDER_THAN_COURSE
                  : ToolVersions.Verdict.FITS;
            }
         }
      } else {
         return ToolVersions.Verdict.FITS;
      }
   }

   private static boolean belowMinimum(List<Integer> version, List<String> minimums) {
      int highestMajor = Integer.MIN_VALUE;

      for (String minimum : minimums) {
         List<Integer> min = parts(minimum);
         if (min.get(0).equals(version.get(0))) {
            return compare(version, min) < 0;
         }

         highestMajor = Math.max(highestMajor, min.get(0));
      }

      return !minimums.isEmpty() && version.get(0) < highestMajor;
   }

   static int compare(List<Integer> a, List<Integer> b) {
      for (int i = 0; i < Math.max(a.size(), b.size()); i++) {
         int x = i < a.size() ? a.get(i) : 0;
         int y = i < b.size() ? b.get(i) : 0;
         if (x != y) {
            return Integer.compare(x, y);
         }
      }

      return 0;
   }

   private static List<Integer> parts(String version) {
      List<Integer> parts = new ArrayList<>();

      for (String part : version.split("\\.")) {
         parts.add(Integer.parseInt(part));
      }

      return parts;
   }

   public enum Verdict {
      FITS,
      OLDER_THAN_COURSE,
      TOO_OLD,
      UNKNOWN;
   }
}
