package com.homework.plugin.task;

import com.homework.plugin.service.PluginPlatform;

public final class RunRoute {
   private RunRoute() {
   }

   public static RunRoute.Exit of(TaskProfile row, String normalizedKey, PluginPlatform module) {
      TaskProfile.Run run = row.run();
      if (run.kind() != TaskProfile.RunKind.IDE && run.kind() != TaskProfile.RunKind.GRADLE) {
         return module == PluginPlatform.PYCHARM && PythonRunSetup.runsOnlyInIdea(normalizedKey) ? RunRoute.Exit.ELSEWHERE : RunRoute.Exit.MODULE;
      } else {
         return run.ides().contains(module) ? RunRoute.Exit.COURSE : RunRoute.Exit.ELSEWHERE;
      }
   }

   public static RunRoute.Exit of(String normalizedKey, PluginPlatform module) {
      return of(TaskProfileRows.forKey(normalizedKey), normalizedKey, module);
   }

   public enum Exit {
      MODULE,
      COURSE,
      ELSEWHERE;
   }
}
