package com.homework.plugin.service.lang;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class GradleUnlinkFailures {
   private final Set<String> failed = ConcurrentHashMap.newKeySet();

   public boolean failed(String folder) {
      return folder != null && this.failed.add(folder);
   }

   public void unlinked(String folder) {
      if (folder != null) {
         this.failed.remove(folder);
      }
   }

   public Set<String> thisRun() {
      return Set.copyOf(this.failed);
   }
}
