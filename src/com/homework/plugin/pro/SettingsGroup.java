package com.homework.plugin.pro;

import com.homework.plugin.service.LocalizationService;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import com.intellij.openapi.actionSystem.Separator;
import com.intellij.openapi.application.ApplicationManager;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SettingsGroup extends DefaultActionGroup {
   public AnAction @NotNull [] getChildren(@Nullable AnActionEvent e) {
      AnAction[] children = super.getChildren(e);
      List<AnAction> withSeparator = new ArrayList<>();

      for (AnAction child : children) {
         if (child instanceof RestoreProjectAction && !withSeparator.isEmpty() && !(withSeparator.get(withSeparator.size() - 1) instanceof Separator)) {
            withSeparator.add(Separator.getInstance());
         }

         withSeparator.add(child);
      }

      AnAction[] var10000 = withSeparator.toArray(AnAction[]::new);
      if (var10000 == null) {
         $$$reportNull$$$0(0);
      }

      return var10000;
   }

   public void update(@NotNull AnActionEvent e) {
      e.getPresentation().setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("pro.settings"));
   }
}
