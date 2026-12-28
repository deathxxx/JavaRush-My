package com.homework.plugin.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PlatformCollections {
   private PlatformCollections() {
   }

   @SafeVarargs
   public static <T> Set<T> setOf(T... items) {
      return new HashSet<>(Arrays.asList(items));
   }

   @SafeVarargs
   public static <T> List<T> listOf(T... items) {
      return new ArrayList<>(Arrays.asList(items));
   }
}
