package com.homework.plugin.service;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.homework.plugin.client.LoginOutcome;
import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.shared.PlatformAddress;
import com.homework.plugin.service.shared.PlatformAddressService;
import com.homework.plugin.service.shared.SettingsProblemMessage;
import com.homework.plugin.service.shared.SettingsReadResult;
import com.homework.plugin.service.shared.SharedFiles;
import com.homework.plugin.service.shared.SharedSettings;
import com.homework.plugin.service.shared.SharedSettingsPublisher;
import com.homework.plugin.ui.AvatarFiles;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.StudentId;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AutoLoginService {
   private final AtomicBoolean attempted = new AtomicBoolean(false);
   private volatile long lastReloginAttemptMillis = 0L;
   private final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   public boolean tryLogin() {
      if (!this.attempted.compareAndSet(false, true)) {
         return false;
      }

      try {
         return this.attemptLogin();
      } catch (Exception e) {
         this.LOG.log(Level.WARNING, "Automatic login failed", e);
         return false;
      }
   }

   private boolean attemptLogin() {
      AuthenticationService authentication = (AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class);
      ObjectNode shared = this.readSharedSettings();
      if (shared != null && this.isOurBrand(shared)) {
         String keyFromFile = SharedSettings.get(shared, "secretKey");
         if (!LoginDecision.shouldLoginAutomatically(keyFromFile, authentication.isAuthenticated())) {
            this.publishOurKeyIfFileHasNone(keyFromFile);
            return false;
         }

         this.restoreSessionFromFile(shared);
         MeProfile profile = PluginHttpClient.getInstance().getUserInfoSync();
         if (Objects.isNull(profile)) {
            LoginOutcome outcome = PluginHttpClient.getInstance().loginBySecretKey(keyFromFile);
            if (!outcome.succeeded()) {
               this.LOG.log(Level.INFO, "Automatic login did not succeed (" + outcome + "), showing the login screen");
               return false;
            }

            profile = PluginHttpClient.getInstance().getUserInfoSync();
         }

         authentication.rememberSuccessfulLogin(keyFromFile);
         this.rememberStudent(profile);
         this.LOG.log(Level.INFO, "Automatic login completed");
         return true;
      } else {
         return false;
      }
   }

   private void publishOurKeyIfFileHasNone(String keyFromFile) {
      String ourKey = this.settings.getSecretKey();
      if (LoginDecision.shouldPublishOurKey(keyFromFile, ourKey)) {
         this.LOG.log(Level.INFO, "Publishing our secret key to the shared file: it had none");
         ((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).publishSecretKey(ourKey);
      }
   }

   public boolean reloginAfterDeadSession() {
      String key = this.settings.getSecretKey();
      if (!LoginDecision.shouldReloginAfterDeadSession(key, this.lastReloginAttemptMillis, System.currentTimeMillis(), 300000L)) {
         return false;
      }

      this.lastReloginAttemptMillis = System.currentTimeMillis();

      try {
         LoginOutcome outcome = PluginHttpClient.getInstance().loginBySecretKey(key);
         if (!outcome.succeeded()) {
            this.LOG.log(Level.INFO, "Re-login after a dead session did not succeed (" + outcome + ")");
            return false;
         } else {
            this.forgetTreeFromDeadSession();
            MeProfile profile = PluginHttpClient.getInstance().getUserInfoSync();
            if (Objects.isNull(profile)) {
               this.LOG.log(Level.WARNING, "Re-login succeeded, but the profile is still empty");
               return false;
            } else {
               this.rememberStudent(profile);
               ((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).sessionRestored();
               this.LOG.log(Level.INFO, "Re-login after a dead session completed");
               return true;
            }
         }
      } catch (Exception e) {
         this.LOG.log(Level.WARNING, "Re-login after a dead session failed", e);
         return false;
      }
   }

   private ObjectNode readSharedSettings() {
      SettingsReadResult result = SharedFiles.settings().read();
      this.tellAboutProblem(result);
      return result instanceof SettingsReadResult.Ok ok ? ok.settings() : null;
   }

   private void tellAboutProblem(SettingsReadResult result) {
      String key = SettingsProblemMessage.keyFor(result);
      if (key != null) {
         this.LOG.log(Level.WARNING, "Shared settings file is unusable: " + result.getClass().getSimpleName());

         try {
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            String product = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
               .getProperty("product.title");
            String text = "settings.file.broken".equals(key)
               ? String.format(localizer.getString(key), product, ((SettingsReadResult.Broken)result).backup())
               : String.format(localizer.getString(key), product);
            PluginNotifications.inform(product, text);
         } catch (Exception e) {
            this.LOG.log(Level.WARNING, "Cannot tell the student about the shared settings file", e);
         }
      }
   }

   private boolean isOurBrand(ObjectNode shared) {
      String apiUrl = SharedSettings.get(shared, "apiUrl");
      if (apiUrl == null) {
         return true;
      } else {
         String host = PlatformAddress.hostOf(apiUrl.toLowerCase(Locale.ROOT));
         String productHost = ((PlatformAddressService)ApplicationManager.getApplication().getService(PlatformAddressService.class)).productHost();
         if (!PlatformAddress.isLoopback(host) && !PlatformAddress.isOurBrand(host, productHost)) {
            this.LOG.log(Level.INFO, "Automatic login skipped: the shared settings file belongs to another brand");
            return false;
         } else {
            return true;
         }
      }
   }

   private void restoreSessionFromFile(ObjectNode shared) {
      String sessionId = SharedSettings.get(shared, "jsessionId");
      if (sessionId != null && this.settings.getPluginJSessionIdCookie() == null) {
         try {
            PluginHttpClient.getInstance().restoreSession(sessionId);
         } catch (Exception e) {
            this.LOG.log(Level.WARNING, "Cannot restore the session from the shared settings file", e);
         }
      }
   }

   private void forgetTreeFromDeadSession() {
      TaskDispatcher dispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
      dispatcher.invalidateSession();
      dispatcher.setTaskTree(null);
      this.settings.setTaskTree(null);
      PluginHttpClient.getInstance().forgetGamesSection();
      this.LOG.log(Level.INFO, "Task tree collected on the dead session is forgotten, both in memory and on disk");
   }

   private void rememberStudent(MeProfile profile) {
      if (!Objects.isNull(profile)) {
         this.settings.setMeProfile(profile);
         this.settings.setUserDisplayName(profile.displayName);
         this.settings.setUserId(StudentId.fromServer(profile.id));
         this.LOG
            .log(Level.INFO, "Student remembered, display name is " + (profile.displayName != null && !profile.displayName.isBlank() ? "present" : "EMPTY"));
         ((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).publishStudent(profile);
         if (Objects.nonNull(profile.pictureUrl) && this.avatarIsMissing()) {
            PluginImageUtil.downloadAndSaveUserAvatar(profile.pictureUrl);
         }

         ((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).userInfoRefreshed();
      }
   }

   private boolean avatarIsMissing() {
      try {
         PluginProjectService projectService = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
         return !AvatarFiles.allPresent(
            Path.of(projectService.getAvatarPathAsString()), Path.of(projectService.getBigAvatarPathAsString()), PluginImageUtil.SCALE_VARIANTS_STRINGS
         );
      } catch (Throwable t) {
         this.LOG.log(Level.WARNING, "Cannot check whether the avatar is on disk; downloading it", t);
         return true;
      }
   }
}
