package com.homework.plugin.visualtree;

public final class EmptyTreeMessage {
   private EmptyTreeMessage() {
   }

   public static EmptyTreeMessage.Reason reasonFor(boolean hasActiveFilters, String searchQuery) {
      boolean searching = searchQuery != null && !searchQuery.isBlank();
      if (hasActiveFilters && searching) {
         return EmptyTreeMessage.Reason.BOTH;
      } else if (searching) {
         return EmptyTreeMessage.Reason.SEARCH;
      } else {
         return hasActiveFilters ? EmptyTreeMessage.Reason.FILTERS : EmptyTreeMessage.Reason.NOT_OUR_CASE;
      }
   }

   public static String messageKey(EmptyTreeMessage.Reason reason) {
      return switch (reason) {
         case FILTERS -> "tasks.empty.filter";
         case SEARCH -> "tasks.empty.search";
         case BOTH -> "tasks.empty.both";
         case NOT_OUR_CASE -> null;
      };
   }

   public static boolean needsQuery(EmptyTreeMessage.Reason reason) {
      return reason == EmptyTreeMessage.Reason.SEARCH || reason == EmptyTreeMessage.Reason.BOTH;
   }

   public enum Reason {
      FILTERS,
      SEARCH,
      BOTH,
      NOT_OUR_CASE;
   }
}
