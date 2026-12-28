package com.homework.plugin.service;

import com.homework.plugin.northpanel.NorthPanelVisualisationMode;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.util.UserDataHolder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

public final class ToolWindowTarget {
   private ToolWindowTarget() {
   }

   public static boolean open(boolean disposed, boolean listedOpen) {
      return !disposed && listedOpen;
   }

   public static <P, W> W pick(P project, Predicate<? super P> open, Function<? super P, ? extends W> byId, Predicate<? super W> disposed) {
      if (project != null && open.test(project)) {
         W window = (W)byId.apply(project);
         return window != null && !disposed.test(window) ? window : null;
      } else {
         return null;
      }
   }

   public static <P extends UserDataHolder> boolean primes(P project, Predicate<? super P> open, Key<Boolean> primed) {
      if (project != null && open.test(project) && project.getUserData(primed) == null) {
         project.putUserData(primed, Boolean.TRUE);
         return true;
      } else {
         return false;
      }
   }

   public static List<ToolWindowTarget.Step> layout(NorthPanelVisualisationMode mode, boolean primes) {
      List<ToolWindowTarget.Step> steps = new ArrayList<>();
      if (primes) {
         steps.add(new ToolWindowTarget.Step("Tasks", true));
         steps.add(new ToolWindowTarget.Step("Condition", true));
         steps.add(new ToolWindowTarget.Step("Tasks", false));
         steps.add(new ToolWindowTarget.Step("Condition", false));
      }

      if (mode == null) {
         return steps;
      }

      switch (mode) {
         case PREPARATION:
            steps.add(new ToolWindowTarget.Step("Condition", false));
            steps.add(new ToolWindowTarget.Step("Tasks", false));
            steps.add(new ToolWindowTarget.Step("Project", false));
            break;
         case TASK_SELECTION:
            steps.add(new ToolWindowTarget.Step("Tasks", true));
            steps.add(new ToolWindowTarget.Step("Condition", false));
            break;
         case DEBUG:
         case TASK_SOLVING:
            steps.add(new ToolWindowTarget.Step("Tasks", true));
            steps.add(new ToolWindowTarget.Step("Condition", true));
      }

      return steps;
   }

   public static <T> void keepWhile(UserDataHolder holder, Key<T> key, T value, Disposable owner) {
      if (Disposer.tryRegister(owner, () -> {
         if (holder.getUserData(key) == value) {
            holder.putUserData(key, null);
         }
      })) {
         holder.putUserData(key, value);
      }
   }

   public record Step(String id, boolean show) {
   }
}
