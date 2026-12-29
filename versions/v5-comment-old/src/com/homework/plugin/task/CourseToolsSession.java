package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CourseToolsSession {
   public static final String MUTED = "com.homework.plugin.courseTool.doNotRemind.";
   private final CourseToolsSession.Flags flags;
   private final Set<TaskProfile.Tool> told = new HashSet<>();
   private final Map<String, List<TaskProfile.ToolNeed>> onScreen = new HashMap<>();

   public CourseToolsSession(CourseToolsSession.Flags flags) {
      this.flags = flags;
   }

   public void decide(
      String course,
      List<TaskProfile.ToolNeed> rowTools,
      List<TaskProfile.Tool> checked,
      List<TaskProfile.Tool> missing,
      boolean asked,
      CourseToolsSession.Screen screen
   ) {
      for (TaskProfile.Tool tool : checked) {
         if (!missing.contains(tool)) {
            this.flags.set("com.homework.plugin.courseTool.doNotRemind." + tool.profileValue(), false);
         }
      }

      List<TaskProfile.Tool> reserved = new ArrayList<>();
      CourseTools.Step step;
      synchronized (this) {
         step = CourseTools.notice(rowTools, checked, missing, tools(this.onScreen.getOrDefault(course, List.of())), this.told, this::muted, asked);
         switch (step.notice()) {
            case SHOW:
               for (TaskProfile.ToolNeed need : step.list()) {
                  if (this.told.add(need.tool())) {
                     reserved.add(need.tool());
                  }
               }

               this.onScreen.put(course, step.list());
               break;
            case WITHDRAW:
               this.onScreen.remove(course);
            case NONE:
         }
      }

      List<TaskProfile.ToolNeed> list = step.list();
      switch (step.notice()) {
         case SHOW:
            if (!screen.show(list, asked, () -> this.goneWithProject(course, list))) {
               synchronized (this) {
                  this.told.removeAll(reserved);
                  this.onScreen.remove(course, list);
               }
            }
            break;
         case WITHDRAW:
            screen.withdraw();
         case NONE:
      }
   }

   public void mute(String course, List<TaskProfile.ToolNeed> list) {
      for (TaskProfile.ToolNeed need : list) {
         this.flags.set("com.homework.plugin.courseTool.doNotRemind." + need.tool().profileValue(), true);
      }

      synchronized (this) {
         this.onScreen.remove(course, list);
      }
   }

   public boolean muted(TaskProfile.Tool tool) {
      return this.flags.get("com.homework.plugin.courseTool.doNotRemind." + tool.profileValue());
   }

   private void goneWithProject(String course, List<TaskProfile.ToolNeed> list) {
      synchronized (this) {
         this.told.removeAll(tools(list));
         this.onScreen.remove(course, list);
      }
   }

   private static List<TaskProfile.Tool> tools(List<TaskProfile.ToolNeed> needs) {
      return needs.stream().map(TaskProfile.ToolNeed::tool).toList();
   }

   public interface Flags {
      boolean get(String var1);

      void set(String var1, boolean var2);
   }

   public interface Screen {
      boolean show(List<TaskProfile.ToolNeed> var1, boolean var2, Runnable var3);

      void withdraw();
   }
}
