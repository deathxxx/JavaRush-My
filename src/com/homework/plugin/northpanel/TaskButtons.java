package com.homework.plugin.northpanel;

import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.service.PluginPlatform;
import com.homework.plugin.service.lang.PluginPlatformService;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskKind;
import com.homework.plugin.task.TaskProfile;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.task.TaskProfiles;
import java.util.Collection;
import java.util.List;

public final class TaskButtons {
   private TaskButtons() {
   }

   public static TaskButtons.Shown byCourse(ProfessionInfo profession, PluginPlatform platform) {
      boolean omitRun = CourseButtons.omitsRun(profession);
      boolean frontEnd = CourseButtons.isFrontEnd(profession);
      return new TaskButtons.Shown(!omitRun, !frontEnd && !omitRun, platform == PluginPlatform.INTELLIJ && !frontEnd);
   }

   public static TaskButtons.Shown byTask(String normalizedKey, boolean hasSolutionScript) {
      return byTask(normalizedKey, rootOf(hasSolutionScript));
   }

   public static TaskButtons.Shown byTask(String normalizedKey, Collection<String> rootNames) {
      return byTask(TaskProfileRows.forKey(normalizedKey), normalizedKey, rootNames);
   }

   static TaskButtons.Shown byTask(String normalizedKey, boolean hasSolutionScript, String rawSwitch) {
      return byTask(normalizedKey, rootOf(hasSolutionScript), rawSwitch);
   }

   static TaskButtons.Shown byTask(String normalizedKey, Collection<String> rootNames, String rawSwitch) {
      return byTask(TaskProfiles.forKey(TaskProfileRows.TABLE, normalizedKey, TaskProfiles.Switches.of(rawSwitch, null)), normalizedKey, rootNames);
   }

   private static TaskButtons.Shown byTask(TaskProfile row, String normalizedKey, Collection<String> rootNames) {
      TaskKind kind = TaskProfiles.kindOf(row, rootNames, normalizedKey);
      return new TaskButtons.Shown(row.runButtonPossible(kind), !row.buttons().debug().hides(), !row.buttons().styleCheck().hides());
   }

   private static Collection<String> rootOf(boolean hasSolutionScript) {
      return hasSolutionScript ? List.of("solution.sh") : List.of();
   }

   public static boolean asksFolder(String normalizedKey) {
      return TaskProfileRows.forKey(normalizedKey).runButtonDependsOnKind();
   }

   public static TaskButtons.Shown forTask(ProfessionInfo profession, PluginPlatform platform, String normalizedKey, boolean hasSolutionScript) {
      return byCourse(profession, platform).and(byTask(normalizedKey, hasSolutionScript));
   }

   public static TaskButtons.Shown forTask(ProfessionInfo profession, PluginPlatform platform, String normalizedKey, Collection<String> rootNames) {
      return byCourse(profession, platform).and(byTask(normalizedKey, rootNames));
   }

   static TaskButtons.Shown forTask(ProfessionInfo profession, PluginPlatform platform, String normalizedKey, boolean hasSolutionScript, String rawSwitch) {
      return byCourse(profession, platform).and(byTask(normalizedKey, hasSolutionScript, rawSwitch));
   }

   static TaskButtons.Shown forTask(ProfessionInfo profession, PluginPlatform platform, String normalizedKey, Collection<String> rootNames, String rawSwitch) {
      return byCourse(profession, platform).and(byTask(normalizedKey, rootNames, rawSwitch));
   }

   public static String keyOf(Task task) {
      return task != null && task.getKey() != null ? task.getNormalizedKey() : null;
   }

   public static PluginPlatform platformOf(PluginPlatformService service) {
      return service == null ? null : service.getPluginPlatform();
   }

   public record Shown(boolean run, boolean debug, boolean styleCheck) {
      TaskButtons.Shown and(TaskButtons.Shown other) {
         return new TaskButtons.Shown(this.run && other.run, this.debug && other.debug, this.styleCheck && other.styleCheck);
      }
   }
}
