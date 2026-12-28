package com.homework.plugin.service;

import com.homework.plugin.util.ProjectKeys;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.ui.BadgeIconSupplier;
import javax.swing.Icon;

final class ConditionMarks {
   private static final Key<Long> CHECK_UNSEEN = ProjectKeys.create("javarush.plugin.conditionCheckUnseen");
   private static final Key<Icon> PLAIN_ICON = ProjectKeys.create("javarush.plugin.conditionPlainIcon");

   private ConditionMarks() {
   }

   static void checkStarted(ToolWindow condition, Long unseen) {
      unmark(condition);
      condition.getProject().putUserData(CHECK_UNSEEN, unseen);
   }

   static void verdict(ToolWindow condition, long check, ConditionReveal.Mark mark) {
      Project project = condition.getProject();
      Long unseen = (Long)project.getUserData(CHECK_UNSEEN);
      ConditionReveal.Mark badge = ConditionReveal.badge(unseen, check, mark, condition.isVisible());
      if (unseen != null && unseen == check) {
         project.putUserData(CHECK_UNSEEN, null);
      }

      Icon plain = project.getUserData(PLAIN_ICON) != null ? (Icon)project.getUserData(PLAIN_ICON) : condition.getIcon();
      if (badge != ConditionReveal.Mark.NONE && plain != null) {
         project.putUserData(PLAIN_ICON, plain);
         BadgeIconSupplier badges = new BadgeIconSupplier(plain);
         condition.setIcon(badge == ConditionReveal.Mark.PASSED ? badges.getSuccessIcon() : badges.getErrorIcon());
      }
   }

   static void shown(ToolWindow condition) {
      condition.getProject().putUserData(CHECK_UNSEEN, null);
      unmark(condition);
   }

   private static void unmark(ToolWindow condition) {
      Icon plain = (Icon)condition.getProject().getUserData(PLAIN_ICON);
      if (plain != null) {
         condition.getProject().putUserData(PLAIN_ICON, null);
         condition.setIcon(plain);
      }
   }
}
