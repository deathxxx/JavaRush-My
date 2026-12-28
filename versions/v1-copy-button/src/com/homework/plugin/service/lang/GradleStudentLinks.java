package com.homework.plugin.service.lang;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class GradleStudentLinks {
   private final Set<String> pending = ConcurrentHashMap.newKeySet();

   public void linked(Collection<String> folders) {
      if (folders != null) {
         for (String folder : folders) {
            if (folder != null) {
               this.pending.add(folder);
            }
         }
      }
   }

   public void loaded(Collection<String> folders) {
      if (folders != null) {
         for (String folder : folders) {
            if (folder != null) {
               this.pending.remove(folder);
            }
         }
      }
   }

   public List<String> take(Collection<String> folders) {
      List<String> students = new ArrayList<>();
      if (folders != null) {
         for (String folder : folders) {
            if (folder != null && this.pending.remove(folder)) {
               students.add(folder);
            }
         }
      }

      return students;
   }
}
