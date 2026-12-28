package com.homework.plugin.service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class WelcomeEntry {
   public static final String LOGIN_TEXT_KEY = "welcome.screen.login";
   public static final String OPEN_TEXT_KEY = "welcome.screen.open";
   static final long AWAIT_POLL_MILLIS = 100L;

   private WelcomeEntry() {
   }

   public static WelcomeEntry.AutoLogin autoLogin(boolean progressCompleted, boolean loginSucceeded) {
      if (!progressCompleted) {
         return WelcomeEntry.AutoLogin.CANCELLED;
      } else {
         return loginSucceeded ? WelcomeEntry.AutoLogin.LOGGED_IN : WelcomeEntry.AutoLogin.FAILED;
      }
   }

   public static WelcomeEntry.Step afterAutoLogin(WelcomeEntry.AutoLogin outcome, boolean loggedIn, boolean studentKnown) {
      return outcome == WelcomeEntry.AutoLogin.CANCELLED ? WelcomeEntry.Step.STOP : next(loggedIn, studentKnown, true);
   }

   public static String textKey(boolean loggedIn, boolean studentKnown) {
      return next(loggedIn, studentKnown, false) == WelcomeEntry.Step.OPEN_PROJECT ? "welcome.screen.open" : "welcome.screen.login";
   }

   public static boolean awaitLogin(Future<Boolean> login, Runnable checkCanceled) {
      while (true) {
         checkCanceled.run();

         try {
            return Boolean.TRUE.equals(login.get(100L, TimeUnit.MILLISECONDS));
         } catch (TimeoutException var5) {
         } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
         } catch (ExecutionException failed) {
            if (failed.getCause() instanceof Error error) {
               throw error;
            }

            return false;
         }
      }
   }

   public static WelcomeEntry.Step next(boolean loggedIn, boolean studentKnown, boolean autoLoginTried) {
      if (loggedIn && studentKnown) {
         return WelcomeEntry.Step.OPEN_PROJECT;
      } else {
         return autoLoginTried ? WelcomeEntry.Step.SHOW_LOGIN : WelcomeEntry.Step.TRY_AUTO_LOGIN;
      }
   }

   public static WelcomeEntry.LoginWindowPlace loginWindowPlace(boolean eventWindowShowing, boolean visibleFrameShowing) {
      if (eventWindowShowing) {
         return WelcomeEntry.LoginWindowPlace.EVENT_WINDOW;
      } else {
         return visibleFrameShowing ? WelcomeEntry.LoginWindowPlace.VISIBLE_FRAME : WelcomeEntry.LoginWindowPlace.FOCUS_CENTER;
      }
   }

   public static boolean shown(boolean projectInContext) {
      return !projectInContext;
   }

   public static boolean forgetsRegisteredProject(boolean registered, boolean disposed) {
      return registered && disposed;
   }

   public enum AutoLogin {
      CANCELLED,
      LOGGED_IN,
      FAILED;
   }

   public enum LoginWindowPlace {
      EVENT_WINDOW,
      VISIBLE_FRAME,
      FOCUS_CENTER;
   }

   public enum Step {
      OPEN_PROJECT,
      TRY_AUTO_LOGIN,
      SHOW_LOGIN,
      STOP;
   }
}
