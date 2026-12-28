package com.homework.plugin.pro;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.NorthPanelVisualisationMode;
import com.homework.plugin.popup.PluginPopupFactory;
import com.homework.plugin.service.AutoLoginService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.LoginDecision;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.WelcomeAutoLogin;
import com.homework.plugin.service.WelcomeEntry;
import com.homework.plugin.util.StudentId;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys;
import com.intellij.openapi.application.Application;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.WindowManager;
import java.awt.Component;
import java.awt.Window;
import java.util.concurrent.Future;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import org.jetbrains.annotations.NotNull;

public class WelcomeLoginAction extends PluginAction {
   public WelcomeLoginAction() {
      this.outliveClosedProjects();
   }

   @NotNull
   public ActionUpdateThread getActionUpdateThread() {
      return ActionUpdateThread.BGT;
   }

   public void update(@NotNull AnActionEvent e) {
      boolean shown = WelcomeEntry.shown(e.getProject() != null);
      e.getPresentation().setEnabledAndVisible(shown);
      if (shown) {
         Application application = ApplicationManager.getApplication();
         String product = ((PluginPropertiesService)application.getService(PluginPropertiesService.class)).getProperty("product.title");
         e.getPresentation()
            .setText(
               String.format(
                  ((LocalizationService)application.getService(LocalizationService.class)).getString(WelcomeEntry.textKey(loggedIn(), studentKnown())), product
               )
            );
      }
   }

   public void actionPerformed(@NotNull AnActionEvent e) {
      Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
      forgetClosedProject();
      boolean loggedInJustNow = false;
      WelcomeEntry.Step step = WelcomeEntry.next(loggedIn(), studentKnown(), false);
      log.log(Level.INFO, "Welcome screen entry: " + step + " (logged in: " + loggedIn() + ", student known: " + studentKnown() + ")");
      Component pressedIn = pressedIn(e);
      if (step == WelcomeEntry.Step.TRY_AUTO_LOGIN) {
         WelcomeEntry.AutoLogin outcome = tryAutoLogin();
         loggedInJustNow = outcome == WelcomeEntry.AutoLogin.LOGGED_IN;
         step = WelcomeEntry.afterAutoLogin(outcome, loggedIn(), studentKnown());
         log.log(Level.INFO, "Welcome screen entry, automatic login " + outcome + ": " + step);
      }

      if (step == WelcomeEntry.Step.OPEN_PROJECT) {
         openCourseProject(loggedInJustNow);
      } else if (step == WelcomeEntry.Step.SHOW_LOGIN) {
         PluginPopupFactory.getInstance().showLoginPopup(loginAnchor(pressedIn, log));
      }
   }

   private static Component pressedIn(AnActionEvent e) {
      Component context = (Component)e.getData(PlatformCoreDataKeys.CONTEXT_COMPONENT);
      if (context == null && e.getInputEvent() != null) {
         context = e.getInputEvent().getComponent();
      }

      return context;
   }

   private static JComponent loginAnchor(Component pressedIn, Logger log) {
      Window window = pressedIn == null ? null : (pressedIn instanceof Window own ? own : SwingUtilities.getWindowAncestor(pressedIn));
      JComponent eventRoot = window instanceof RootPaneContainer container ? container.getRootPane() : null;
      JFrame frame = WindowManager.getInstance().findVisibleFrame();
      JComponent frameRoot = frame == null ? null : frame.getRootPane();
      WelcomeEntry.LoginWindowPlace place = WelcomeEntry.loginWindowPlace(
         eventRoot != null && eventRoot.isShowing(), frameRoot != null && frameRoot.isShowing()
      );
      log.log(Level.INFO, "Welcome screen entry: login window over " + place + (window != null ? " (" + window.getClass().getSimpleName() + ")" : ""));

      return switch (place) {
         case EVENT_WINDOW -> eventRoot;
         case VISIBLE_FRAME -> frameRoot;
         case FOCUS_CENTER -> null;
      };
   }

   private static void forgetClosedProject() {
      PluginRegistry registry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
      Project registered = registry.getCurrentProject();
      if (WelcomeEntry.forgetsRegisteredProject(registered != null, registered != null && registered.isDisposed())) {
         registry.setCurrentProject(null);
      }
   }

   private static WelcomeEntry.AutoLogin tryAutoLogin() {
      Application application = ApplicationManager.getApplication();
      Future<Boolean> login = application.executeOnPooledThread(() -> ((AutoLoginService)application.getService(AutoLoginService.class)).tryLogin());
      return WelcomeAutoLogin.await(
         ProgressManager.getInstance(),
         ((LocalizationService)application.getService(LocalizationService.class)).getString("plugin.login.title"),
         login,
         ProgressManager::checkCanceled
      );
   }

   private static void openCourseProject(boolean loggedInJustNow) {
      Application application = ApplicationManager.getApplication();
      if (loggedInJustNow) {
         ((UIRepaintService)application.getService(UIRepaintService.class)).setCurrentVisualisationMode(NorthPanelVisualisationMode.TASK_SELECTION);
      }

      ((PluginProjectService)application.getService(PluginProjectService.class)).prepareProjectOrOfferToOpen();
   }

   private static boolean loggedIn() {
      return LoginDecision.isLoggedIn(settings().getSecretKey());
   }

   private static boolean studentKnown() {
      return StudentId.isKnown(settings().getUserId());
   }

   private static PropertiesPersistenceService settings() {
      return (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
   }
}
