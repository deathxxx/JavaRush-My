package com.homework.plugin.service.lang;

public final class ProjectViewSwitch {
   private ProjectViewSwitch() {
   }

   public static ProjectViewSwitch.Plan decide(boolean hadPrevious, int toExclude, int toInclude) {
      if (toExclude > 0) {
         return ProjectViewSwitch.Plan.EXCLUDE_AND_INCLUDE;
      } else {
         return !hadPrevious && toInclude != 0 ? ProjectViewSwitch.Plan.INCLUDE_ONLY : ProjectViewSwitch.Plan.NOTHING;
      }
   }

   public enum Plan {
      NOTHING,
      INCLUDE_ONLY,
      EXCLUDE_AND_INCLUDE;
   }
}
