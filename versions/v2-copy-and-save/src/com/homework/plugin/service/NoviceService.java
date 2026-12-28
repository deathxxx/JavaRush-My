package com.homework.plugin.service;

import com.intellij.openapi.application.ApplicationManager;

public final class NoviceService {
   public void switchMode(boolean isNovice) {
      if (isNovice) {
         this.switchToNoviceMode();
         PluginToolWindowManager.getInstance().initiateToolWindows();
      } else {
         this.switchToProMode();
      }
   }

   public void switchToNoviceMode() {
      if (InterfaceScope.mayHideIdeChrome(true, true)) {
         IdeaInterfaceService interfaceService = (IdeaInterfaceService)ApplicationManager.getApplication().getService(IdeaInterfaceService.class);
         interfaceService.hideIdeaNavBars();
      }
   }

   public void switchToProMode() {
      IdeaInterfaceService interfaceService = (IdeaInterfaceService)ApplicationManager.getApplication().getService(IdeaInterfaceService.class);
      if (InterfaceScope.proModeShowsIdeChromeAlways()) {
         interfaceService.showIdeaNavBars();
      } else {
         interfaceService.restoreIdeChromeOnce(true);
      }
   }
}
