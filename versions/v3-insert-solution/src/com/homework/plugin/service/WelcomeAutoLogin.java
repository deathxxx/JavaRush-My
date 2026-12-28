package com.homework.plugin.service;

import com.intellij.openapi.progress.ProgressManager;
import java.util.concurrent.Future;

public final class WelcomeAutoLogin {
   private WelcomeAutoLogin() {
   }

   public static WelcomeEntry.AutoLogin await(ProgressManager progress, String title, Future<Boolean> login, Runnable checkCanceled) {
      boolean[] loggedIn = new boolean[]{false};
      Runnable waitForLogin = () -> loggedIn[0] = WelcomeEntry.awaitLogin(login, checkCanceled);
      boolean completed = progress.runProcessWithProgressSynchronously(waitForLogin, title, true, null);
      return WelcomeEntry.autoLogin(completed, loggedIn[0]);
   }
}
