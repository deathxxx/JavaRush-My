package com.homework.plugin.service;

import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DoNotAskOption;
import com.intellij.openapi.ui.MessageDialogBuilder;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.DoNotAskOption.Adapter;
import com.intellij.openapi.ui.MessageDialogBuilder.YesNo;

public final class SolutionReveal {
   static final String DO_NOT_ASK_KEY = "com.homework.plugin.solution.doNotAsk";

   private SolutionReveal() {
   }

   public static boolean shouldAsk(boolean doNotAskRemembered) {
      return !doNotAskRemembered;
   }

   public static boolean confirmed(Project project, final LocalizationService localizer) {
      final PropertiesComponent memory = PropertiesComponent.getInstance();
      if (!shouldAsk(memory.getBoolean("com.homework.plugin.solution.doNotAsk", false))) {
         return true;
      }

      DoNotAskOption doNotAsk = new Adapter() {
         public void rememberChoice(boolean isSelected, int exitCode) {
            if (isSelected && exitCode == 0) {
               memory.setValue("com.homework.plugin.solution.doNotAsk", true);
            }
         }

         public String getDoNotShowMessage() {
            return localizer.getString("solution.confirm.remember");
         }
      };
      return ((YesNo)((YesNo)((YesNo)((YesNo)MessageDialogBuilder.yesNo(localizer.getString("solution.confirm.title"), localizer.getString("solution.confirm"))
                     .yesText(localizer.getString("button.yes")))
                  .noText(localizer.getString("button.no")))
               .icon(Messages.getQuestionIcon()))
            .doNotAsk(doNotAsk))
         .ask(project);
   }
}
