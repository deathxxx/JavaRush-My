package com.homework.plugin.task;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.function.Predicate;

public final class PartsByStatus {
   public static final String PROPERTY = "javarush.plugin.parts-by-status";

   private PartsByStatus() {
   }

   public static boolean enabled(String rawValue) {
      return rawValue == null || !"false".equalsIgnoreCase(rawValue.trim());
   }

   public static boolean enabled() {
      return enabled(System.getProperty("javarush.plugin.parts-by-status"));
   }

   public static String openKey(String requestedKey, PartsByStatus.Route route, boolean enabled) {
      return enabled && route == PartsByStatus.Route.RESET && PartKey.isPart(requestedKey) ? PartKey.withNumber(requestedKey, 1) : requestedKey;
   }

   public static Map<String, TaskStatus> collect(
      String requestedKey, TaskStatus requestedStatus, Map<String, TaskStatus> fromTree, Map<String, TaskStatus> fromIndex
   ) {
      Map<String, TaskStatus> parts = new HashMap<>();
      String folder = PartKey.withoutSuffix(requestedKey);
      if (!PartKey.isPart(requestedKey)) {
         return parts;
      }

      for (Map<String, TaskStatus> source : List.of(fromIndex == null ? Map.of() : fromIndex, fromTree == null ? Map.of() : fromTree)) {
         for (Entry<String, TaskStatus> entry : source.entrySet()) {
            String key = entry.getKey();
            if (PartKey.isPart(key) && folder.equals(PartKey.withoutSuffix(key))) {
               if (known(entry.getValue())) {
                  parts.put(key, entry.getValue());
               } else if (entry.getValue() == TaskStatus.UNKNOWN) {
                  parts.putIfAbsent(key, TaskStatus.UNKNOWN);
               }
            }
         }
      }

      if (known(requestedStatus)) {
         parts.put(requestedKey, requestedStatus);
      }

      return parts;
   }

   public static Map<String, TaskStatus> fromTasks(Collection<Task> tasks) {
      Map<String, TaskStatus> result = new HashMap<>();
      if (tasks != null) {
         for (Task task : tasks) {
            if (task != null && PartKey.isPart(task.getKey())) {
               result.put(task.getKey(), task.getTaskStatus());
            }
         }
      }

      return result;
   }

   public static Map<String, TaskStatus> fromIndex(Collection<String> keys, Function<String, TaskStatus> statusOf) {
      Map<String, TaskStatus> result = new HashMap<>();
      if (keys != null) {
         for (String key : keys) {
            if (PartKey.isPart(key)) {
               result.put(key, statusOf.apply(key));
            }
         }
      }

      return result;
   }

   public static boolean frozenByReset(String requestedKey, boolean resetThisSession, Map<String, TaskStatus> fromIndex) {
      return resetThisSession && PartKey.isPart(requestedKey) && collect(requestedKey, null, null, fromIndex).isEmpty();
   }

   private static boolean known(TaskStatus status) {
      return status != null && status != TaskStatus.UNKNOWN;
   }

   public static OptionalInt current(Map<Integer, TaskStatus> byNumber) {
      Integer open = null;
      int solved = 0;

      for (Entry<Integer, TaskStatus> entry : byNumber.entrySet()) {
         TaskStatus status = entry.getValue();
         if (isOpen(status)) {
            if (open != null) {
               return OptionalInt.empty();
            }

            open = entry.getKey();
         } else if (isSolved(status)) {
            solved = Math.max(solved, entry.getKey());
         } else if (!isClosed(status)) {
            return OptionalInt.empty();
         }
      }

      int current = open != null ? open : solved;
      if (current == 0) {
         return OptionalInt.empty();
      }

      for (Entry<Integer, TaskStatus> entry : byNumber.entrySet()) {
         int number = entry.getKey();
         TaskStatus status = entry.getValue();
         if (number < current && !isSolved(status) || number > current && !isClosed(status)) {
            return OptionalInt.empty();
         }
      }

      return OptionalInt.of(current);
   }

   public static PartsByStatus.Decision decideFromSources(
      String requestedKey,
      TaskStatus requestedStatus,
      Map<String, TaskStatus> fromTree,
      Map<String, TaskStatus> fromIndex,
      boolean resetThisSession,
      TaskFolder folder,
      Predicate<String> marked,
      PartsByStatus.Route route,
      boolean enabled
   ) {
      boolean sourcesKnowProject = !collect(requestedKey, null, fromTree, fromIndex).isEmpty();
      return enabled && route == PartsByStatus.Route.OPEN && frozenByReset(requestedKey, resetThisSession, fromIndex)
         ? legacy(requestedKey, "reset in this IDE session, the statuses of its parts are a snapshot from before the reset")
         : decide(requestedKey, collect(requestedKey, requestedStatus, fromTree, fromIndex), sourcesKnowProject, folder, marked, route, enabled);
   }

   public static PartsByStatus.Decision decide(
      String requestedKey, Map<String, TaskStatus> parts, TaskFolder folder, Predicate<String> marked, PartsByStatus.Route route, boolean enabled
   ) {
      return decide(requestedKey, parts, true, folder, marked, route, enabled);
   }

   private static PartsByStatus.Decision decide(
      String requestedKey,
      Map<String, TaskStatus> parts,
      boolean sourcesKnowProject,
      TaskFolder folder,
      Predicate<String> marked,
      PartsByStatus.Route route,
      boolean enabled
   ) {
      PartsByStatus.Decision decision = kind(requestedKey, parts, sourcesKnowProject, folder, marked, route, enabled);
      return new PartsByStatus.Decision(decision.kind(), decision.openKey(), decision.requestKey(), decision.why(), forgetMarksAfter(decision, folder));
   }

   private static String forgetMarksAfter(PartsByStatus.Decision decision, TaskFolder folder) {
      if (folder == TaskFolder.GONE && decision.kind() != PartsByStatus.Kind.LEGACY) {
         return decision.requestKey() != null ? decision.requestKey() : decision.openKey();
      } else {
         return null;
      }
   }

   public static boolean savesDocuments(PartsByStatus.Kind kind) {
      return kind == PartsByStatus.Kind.LAYOUT_CURRENT || kind == PartsByStatus.Kind.FILL_MISSING;
   }

   private static PartsByStatus.Decision kind(
      String requestedKey,
      Map<String, TaskStatus> parts,
      boolean sourcesKnowProject,
      TaskFolder folder,
      Predicate<String> marked,
      PartsByStatus.Route route,
      boolean enabled
   ) {
      if (!enabled) {
         return legacy(requestedKey, "switched off: -Djavarush.plugin.parts-by-status=false");
      } else if (!PartKey.isPart(requestedKey)) {
         return legacy(requestedKey, "not a part");
      } else {
         String open = openKey(requestedKey, route, true);
         Map<Integer, TaskStatus> byNumber = route == PartsByStatus.Route.RESET
            ? afterReset(parts == null ? Set.of() : parts.keySet(), open)
            : byNumber(parts, open);
         OptionalInt current = current(byNumber);
         int number = PartKey.number(open).getAsInt();
         TaskStatus status = byNumber.get(number);
         boolean empty = folder == TaskFolder.GONE || folder == TaskFolder.EMPTY;
         if (status == TaskStatus.PREASSIGNED || current.isPresent() && number > current.getAsInt() && isClosed(status)) {
            return empty && current.isPresent()
               ? request(PartsByStatus.Kind.LAYOUT_CURRENT, open, PartKey.withNumber(open, current.getAsInt()), "closed part, folder " + folder)
               : disk(open, "closed part, folder " + folder + (current.isPresent() ? "" : ", current part unknown"));
         } else if (isSolved(status) && !sourcesKnowProject) {
            return disk(open, "solved part, statuses of the other parts unknown, folder " + folder);
         } else if (current.isEmpty()) {
            return legacy(open, "no chain of part statuses " + byNumber);
         } else {
            String currentKey = PartKey.withNumber(open, current.getAsInt());
            if (status == null || number > current.getAsInt()) {
               return legacy(open, "status of the part is unknown");
            } else if (isSolved(status)) {
               return empty
                  ? request(PartsByStatus.Kind.LAYOUT_CURRENT, open, currentKey, "solved part, folder " + folder)
                  : disk(open, "solved part, folder " + folder);
            } else if (empty) {
               return request(PartsByStatus.Kind.LAYOUT_CURRENT, open, currentKey, "current part, folder " + folder);
            } else if (folder != TaskFolder.FILES) {
               return legacy(open, "current part, folder " + folder);
            } else if (marked != null && marked.test(open)) {
               return disk(open, "current part, marked, folder has files");
            } else {
               return status == TaskStatus.IN_PROGRESS
                  ? request(PartsByStatus.Kind.FILL_MISSING, open, open, "current part already validated, not marked, folder has files")
                  : legacy(open, "current part not validated yet, not marked, folder has files (stage 2)");
            }
         }
      }
   }

   private static Map<Integer, TaskStatus> byNumber(Map<String, TaskStatus> parts, String open) {
      Map<Integer, TaskStatus> result = new TreeMap<>();
      if (parts == null) {
         return result;
      }

      String folder = PartKey.withoutSuffix(open);

      for (Entry<String, TaskStatus> entry : parts.entrySet()) {
         OptionalInt number = PartKey.number(entry.getKey());
         if (number.isPresent() && folder.equals(PartKey.withoutSuffix(entry.getKey())) && entry.getValue() != null) {
            result.put(number.getAsInt(), entry.getValue());
         }
      }

      return result;
   }

   static Map<Integer, TaskStatus> afterReset(Collection<String> knownKeys, String firstKey) {
      Map<Integer, TaskStatus> result = new TreeMap<>();
      String folder = PartKey.withoutSuffix(firstKey);

      for (String key : knownKeys) {
         OptionalInt number = PartKey.number(key);
         if (number.isPresent() && folder.equals(PartKey.withoutSuffix(key))) {
            result.put(number.getAsInt(), TaskStatus.PREASSIGNED);
         }
      }

      result.put(1, TaskStatus.ASSIGNED);
      return result;
   }

   public static boolean warnsOnValidate(
      String key,
      TaskStatus status,
      Map<String, TaskStatus> fromTree,
      Map<String, TaskStatus> fromIndex,
      boolean resetThisSession,
      Predicate<String> marked,
      boolean enabled
   ) {
      if (!enabled || !PartKey.isPart(key) || !isSolved(status) || frozenByReset(key, resetThisSession, fromIndex)) {
         return false;
      }

      if (collect(key, null, fromTree, fromIndex).isEmpty()) {
         return true;
      }

      Map<String, TaskStatus> parts = collect(key, status, fromTree, fromIndex);
      OptionalInt current = current(byNumber(parts, key));
      return !current.isEmpty() && current.getAsInt() == PartKey.number(key).getAsInt() ? parts.size() > 1 && (marked == null || !marked.test(key)) : true;
   }

   private static PartsByStatus.Decision legacy(String open, String why) {
      return new PartsByStatus.Decision(PartsByStatus.Kind.LEGACY, open, null, why, null);
   }

   private static PartsByStatus.Decision disk(String open, String why) {
      return new PartsByStatus.Decision(PartsByStatus.Kind.DISK, open, null, why, null);
   }

   private static PartsByStatus.Decision request(PartsByStatus.Kind kind, String open, String requestKey, String why) {
      return new PartsByStatus.Decision(kind, open, requestKey, why, null);
   }

   private static boolean isOpen(TaskStatus status) {
      return status == TaskStatus.ASSIGNED || status == TaskStatus.IN_PROGRESS;
   }

   private static boolean isSolved(TaskStatus status) {
      return status == TaskStatus.SOLVED || status == TaskStatus.SOLVED_FINAL;
   }

   private static boolean isClosed(TaskStatus status) {
      return status == TaskStatus.PREASSIGNED || status == TaskStatus.UNKNOWN;
   }

   public static boolean loadsCondition(PartsByStatus.Route route, boolean partReplaced) {
      return partReplaced || route == PartsByStatus.Route.RESET;
   }

   public record Decision(PartsByStatus.Kind kind, String openKey, String requestKey, String why, String forgetMarksAfter) {
      @Override
      public String toString() {
         return this.kind
            + " open="
            + this.openKey
            + (this.requestKey == null ? "" : " request=" + this.requestKey)
            + (this.forgetMarksAfter == null ? "" : " forget-marks-after=" + this.forgetMarksAfter)
            + " ("
            + this.why
            + ")";
      }
   }

   public enum Kind {
      LEGACY,
      DISK,
      LAYOUT_CURRENT,
      FILL_MISSING;
   }

   public enum Route {
      OPEN,
      RESET;
   }
}
