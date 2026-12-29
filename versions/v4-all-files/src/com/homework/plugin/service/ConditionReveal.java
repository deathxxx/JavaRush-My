package com.homework.plugin.service;

import com.homework.plugin.client.dto.TaskRunResult;
import com.intellij.openapi.wm.ToolWindowAnchor;
import com.intellij.openapi.wm.ToolWindowType;

public final class ConditionReveal {
   public static final String TERMINAL = "Terminal";

   private ConditionReveal() {
   }

   public static boolean crowdsTerminal(ConditionReveal.Place condition, boolean conditionVisible, ConditionReveal.Place terminal) {
      return !conditionVisible && terminal != null && !detached(condition.type()) && !detached(terminal.type())
         ? condition.anchor().equals(terminal.anchor())
         : false;
   }

   private static boolean detached(ToolWindowType type) {
      return type == ToolWindowType.FLOATING || type == ToolWindowType.WINDOWED;
   }

   public static ConditionReveal.Mark badge(Long unseen, long check, ConditionReveal.Mark mark, boolean conditionVisible) {
      return unseen != null && unseen == check && !conditionVisible ? mark : ConditionReveal.Mark.NONE;
   }

   public static ConditionReveal.Mark mark(TaskRunResult result) {
      if (result == null) {
         return ConditionReveal.Mark.NONE;
      } else if (result.compilationResult != null && Boolean.FALSE.equals(result.compilationResult.compilationStatus)) {
         return ConditionReveal.Mark.FAILED;
      } else {
         return result.validationResult != null && Boolean.TRUE.equals(result.validationResult.validationStatus)
            ? ConditionReveal.Mark.PASSED
            : ConditionReveal.Mark.FAILED;
      }
   }

   public enum Mark {
      NONE,
      FAILED,
      PASSED;
   }

   public record Place(ToolWindowAnchor anchor, boolean split, ToolWindowType type) {
   }
}
