package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class TaskProfileTable {
   private final TaskProfile legacy;
   private final List<TaskProfile> rows;
   private final List<String> segments;

   private TaskProfileTable(TaskProfile legacy, List<TaskProfile> rows) {
      this.legacy = legacy;
      this.rows = rows;
      List<String> segments = new ArrayList<>();

      for (TaskProfile row : rows) {
         segments.add("." + row.family() + ".");
      }

      this.segments = List.copyOf(segments);
   }

   public static TaskProfileTable of(TaskProfile legacy, List<TaskProfile> rows) {
      if (!legacy.isLegacy()) {
         throw new IllegalArgumentException("первая — строка старых курсов, без семейства и курса: " + legacy.family());
      }

      if (!legacy.behindShellSwitch().isEmpty()) {
         throw new IllegalArgumentException("выключатели гасят поля до значений LEGACY — у самой LEGACY гасить нечего");
      }

      Set<String> families = new HashSet<>();
      Set<String> professions = new HashSet<>();

      for (TaskProfile row : rows) {
         if (row.isLegacy()) {
            throw new IllegalArgumentException("строка старых курсов — одна, первым параметром");
         }

         if (!families.add(row.family())) {
            throw new IllegalArgumentException("семейство повторяется: " + row.family());
         }

         if (!professions.add(row.profession())) {
            throw new IllegalArgumentException("курс повторяется: " + row.profession());
         }
      }

      return new TaskProfileTable(legacy, List.copyOf(rows));
   }

   public TaskProfile legacy() {
      return this.legacy;
   }

   public List<TaskProfile> rows() {
      return this.rows;
   }

   public List<String> families() {
      List<String> families = new ArrayList<>();

      for (TaskProfile row : this.rows) {
         families.add(row.family());
      }

      return List.copyOf(families);
   }

   TaskProfile rowForKey(String key) {
      if (key != null) {
         for (int i = 0; i < this.rows.size(); i++) {
            if (key.contains(this.segments.get(i))) {
               return this.rows.get(i);
            }
         }
      }

      return this.legacy;
   }

   TaskProfile rowForCourse(String profession) {
      if (profession != null) {
         for (TaskProfile row : this.rows) {
            if (profession.equals(row.profession())) {
               return row;
            }
         }
      }

      return this.legacy;
   }
}
