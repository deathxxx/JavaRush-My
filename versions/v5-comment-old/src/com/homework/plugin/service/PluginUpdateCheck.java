package com.homework.plugin.service;

public final class PluginUpdateCheck {
   private PluginUpdateCheck() {
   }

   public static boolean isNewer(String available, String installed) {
      int[] left = parse(available);
      int[] right = parse(installed);
      if (left != null && right != null) {
         for (int i = 0; i < Math.max(left.length, right.length); i++) {
            int a = i < left.length ? left[i] : 0;
            int b = i < right.length ? right[i] : 0;
            if (a != b) {
               return a > b;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static int[] parse(String version) {
      if (version == null) {
         return null;
      }

      String trimmed = version.strip();
      if (!trimmed.isEmpty() && !trimmed.equals("unknown")) {
         String[] parts = trimmed.split("\\.");
         int[] numbers = new int[parts.length];

         for (int i = 0; i < parts.length; i++) {
            try {
               numbers[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
               return null;
            }
         }

         return numbers;
      } else {
         return null;
      }
   }
}
