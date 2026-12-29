package com.homework.plugin.service;

import com.homework.plugin.client.LoginOutcome;
import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.NorthPanelVisualisationMode;
import com.homework.plugin.service.shared.SharedSettingsPublisher;
import com.homework.plugin.service.synchronizer.SynchronizeManager;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.SafeCallback;
import com.homework.plugin.util.StudentId;
import com.homework.plugin.util.WeakListeners;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.ui.Messages;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class AuthenticationService {
   private static final long SHARED_FILE_TIMEOUT_SECONDS = 2L;
   private final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final PluginProjectService projectService = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
   private final SynchronizeManager synchronizeManager = SynchronizeManager.getInstance();
   private final TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
   private final List<AuthenticationService.AuthenticationListener> authenticationListeners = new ArrayList<>();
   private final WeakListeners<AuthenticationService.AuthenticationListener> userInfoRefreshedListeners = new WeakListeners<>();
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   public boolean loginWithSecretKey(String secretKey) {
      PluginHttpClient httpClient = PluginHttpClient.getInstance();
      LoginOutcome[] result = new LoginOutcome[]{LoginOutcome.REJECTED};
      String key = secretKey == null ? "" : secretKey.trim();
      this.runWithProgress(() -> result[0] = httpClient.loginBySecretKey(key), "plugin.login.title");
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      if (result[0].succeeded()) {
         if (LoginDecision.isAnotherStudent(this.settings.getSecretKey(), key)) {
            this.forgetPreviousStudent();
         }

         PluginHttpClient.getInstance().forgetGamesSection();
         this.rememberSuccessfulLogin(key);
         this.loginCompleted();
         return true;
      } else {
         String text = result[0] == LoginOutcome.UNREACHABLE ? localizer.getString("login.unreachable") : localizer.getString("login.failed");
         Messages.showErrorDialog(text, localizer.getString("window.error.title"));
         return false;
      }
   }

   void rememberSuccessfulLogin(String secretKey) {
      this.settings.setSecretKey(secretKey);
      ((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).publishSecretKey(secretKey);
   }

   public boolean isAuthenticated() {
      return LoginDecision.isLoggedIn(this.settings.getSecretKey());
   }

   public void addAuthenticationListener(AuthenticationService.AuthenticationListener authenticationListener) {
      this.authenticationListeners.add(authenticationListener);
   }

   public void removeAuthenticationListener(AuthenticationService.AuthenticationListener authenticationListener) {
      this.authenticationListeners.remove(authenticationListener);
   }

   public void addUserInfoRefreshedListener(AuthenticationService.AuthenticationListener authenticationListener) {
      this.userInfoRefreshedListeners.add(authenticationListener);
   }

   public void userInfoRefreshed() {
      ApplicationManager.getApplication().invokeLater(() -> {
         this.LOG.log(Level.INFO, "User info refreshed, listeners: " + this.userInfoRefreshedListeners.size());
         this.userInfoRefreshedListeners.forEach(AuthenticationService.AuthenticationListener::completed);
      }, ModalityState.any(), PluginUnload.EXPIRED);
   }

   public void sessionRestored() {
      ApplicationManager.getApplication().invokeLater(this::notifyAuthenticationListeners, ModalityState.any(), PluginUnload.EXPIRED);
   }

   private void notifyAuthenticationListeners() {
      for (AuthenticationService.AuthenticationListener listener : new ArrayList<>(this.authenticationListeners)) {
         listener.completed();
      }
   }

   public void loginCompleted() {
      this.notifyAuthenticationListeners();
      CompletableFuture<MeProfile> userInfo = PluginHttpClient.getInstance().getUserInfo();
      if (Objects.isNull(userInfo)) {
         this.LOG.log(Level.SEVERE, "UserInfo is null");
      } else {
         userInfo.whenComplete(SafeCallback.guarded("profile after login", this.LOG, (meProfile, throwable) -> {
            if (Objects.nonNull(throwable)) {
               this.LOG.log(Level.SEVERE, "Error while retrieving UserInfo", throwable);
            } else if (Objects.isNull(meProfile)) {
               this.LOG.log(Level.INFO, "MeProfile is empty after login, session looks dead");
            } else {
               this.LOG.log(Level.INFO, "UserInfo received");

               try {
                  this.settings.setMeProfile(meProfile);
                  this.settings.setUserDisplayName(meProfile.displayName);
                  this.settings.setUserId(StudentId.fromServer(meProfile.id));
                  ((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).publishStudent(meProfile);
               } catch (Exception e) {
                  this.LOG.log(Level.SEVERE, "Error while parsing UserInfo", e);
               }

               this.projectService.prepareAndInitProject();
               if (Objects.nonNull(meProfile)) {
                  PluginImageUtil.downloadAndSaveUserAvatar(meProfile.pictureUrl);
               }

               this.userInfoRefreshed();
               this.synchronizeManager.startSynchronizers();
            }
         }));
      }

      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      repaintService.setCurrentVisualisationMode(NorthPanelVisualisationMode.TASK_SELECTION);
      PluginToolWindowManager.getInstance().showTaskToolWindow();
   }

   public void logout() {
      this.runWithProgress(() -> {
         PluginHttpClient.getInstance().logout();
         this.forgetLogin();
      }, "plugin.logout.title");
      this.forgetPreviousStudent();
      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      this.settings.setLastVisualizationMode(null);
      repaintService.setCurrentVisualisationMode(NorthPanelVisualisationMode.PREPARATION);
      PluginToolWindowManager.getInstance().initiateToolWindows();
      SynchronizeManager synchronizeManager = SynchronizeManager.getInstance();
      synchronizeManager.stopSynchronizers();
      this.LOG.log(Level.INFO, "Synchronizers stopped.");
      this.LOG.log(Level.INFO, "Logout completed.");
   }

   void forgetPreviousStudent() {
      this.settings.setUserId(null);
      this.settings.setUserDisplayName(null);
      this.settings.clearMeProfile();
      this.settings.setCurrentTaskKey(null);
      this.settings.setExpansionState(null);
      ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).forgetMyTree();
      this.taskDispatcher.cleanupAfterLogout();
      PluginHttpClient.getInstance().forgetGamesSection();
      this.LOG.log(Level.INFO, "Traces of the previous student are forgotten");
   }

   private void runWithProgress(Runnable blockingPart, String titleKey) {
      if (!ApplicationManager.getApplication().isDispatchThread()) {
         blockingPart.run();
      } else {
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         ProgressManager.getInstance()
            .runProcessWithProgressSynchronously(
               blockingPart,
               localizer.getString(titleKey),
               false,
               ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject()
            );
      }
   }

   private void forgetLogin() {
      try {
         if (CookieHandler.getDefault() instanceof CookieManager manager) {
            manager.getCookieStore().removeAll();
         }
      } catch (Exception e) {
         this.LOG.log(Level.WARNING, "Cannot clear cookie store", e);
      }

      this.settings.setPluginJSessionIdCookie(null);
      this.settings.setPluginJSessionIdCookieURIHost(null);
      this.settings.setSecretKey(null);
      this.awaitSharedFile(((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).forgetLogin());
   }

   private void awaitSharedFile(Future<?> written) {
      try {
         written.get(2L, TimeUnit.SECONDS);
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
         this.LOG.log(Level.WARNING, "Interrupted while writing the logout to the shared settings file");
      } catch (TimeoutException | ExecutionException e) {
         this.LOG.log(Level.WARNING, "Cannot write the logout to the shared settings file", e);
      }
   }

   public interface AuthenticationListener {
      void completed();
   }
}
