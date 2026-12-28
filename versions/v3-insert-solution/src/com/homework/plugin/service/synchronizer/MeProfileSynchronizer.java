package com.homework.plugin.service.synchronizer;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorDetailsFile;
import com.homework.plugin.service.AuthenticationService;
import com.homework.plugin.service.AutoLoginService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.shared.SharedSettingsPublisher;
import com.homework.plugin.task.TaskTrees;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.util.SafeCallback;
import com.homework.plugin.util.StudentId;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

final class MeProfileSynchronizer {
   private static final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   public void synchronizeMeProfile(long mark) {
      PluginHttpClient.getInstance().getUserInfo().whenComplete(SafeCallback.guarded("periodic profile synchronization", this.LOG, (meProfile, throwable) -> {
         if (Objects.nonNull(throwable)) {
            this.LOG.log(Level.SEVERE, "Error while retrieving UserInfo: " + throwable.getClass().getSimpleName(), throwable);
            SynchronizeManager.getInstance().profileRequestFailed(mark);
         } else if (Objects.isNull(meProfile)) {
            this.LOG.log(Level.INFO, "MeProfile is empty, session looks dead — trying to log in again");
            ((AutoLoginService)ApplicationManager.getApplication().getService(AutoLoginService.class)).reloginAfterDeadSession();
            SynchronizeManager.getInstance().profileRequestFailed(mark);
         } else {
            SynchronizeManager.getInstance().profileArrived();

            try {
               ProfileArrival.apply(meProfile, new MeProfileSynchronizer.IdeEffects());
            } catch (Exception e) {
               this.LOG.log(Level.SEVERE, "Error while parsing UserInfo", e);
            }
         }
      }));
   }

   private void syncTasksBy(TaskSyncDecision.Kind kind) {
      TaskSyncDecision.act(kind, new MeProfileSynchronizer.IdeRequests());
   }

   static void deriveInterfaceLanguage() {
      try {
         ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).setDefaultLanguage();
      } catch (RuntimeException e) {
         ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class))
            .getLogger()
            .log(Level.WARNING, "Cannot derive the interface language from the profile", e);
      }
   }

   private final class IdeEffects implements ProfileArrival.Effects {
      @Override
      public MeProfile savedProfile() {
         return MeProfileSynchronizer.settings.getMeProfile();
      }

      @Override
      public boolean treeHasTasks() {
         return TaskTrees.isUsable(((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getTaskTree());
      }

      @Override
      public boolean treeOnScreen() {
         return ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).taskTreeIsOnScreen();
      }

      @Override
      public void forgetGamesSection() {
         PluginHttpClient.getInstance().forgetGamesSection();
      }

      @Override
      public void forgetTaskDetails(String userId) {
         ApplicationManager.getApplication().executeOnPooledThread(() -> MentorDetailsFile.forgetAll(userId, this.log()));
      }

      @Override
      public void synchronizeTasks(TaskSyncDecision.Kind kind) {
         MeProfileSynchronizer.this.syncTasksBy(kind);
      }

      @Override
      public void downloadAvatar(String pictureUrl) {
         PluginImageUtil.downloadAndSaveUserAvatar(pictureUrl);
      }

      @Override
      public void remember(MeProfile fresh) {
         MeProfileSynchronizer.settings.setMeProfile(fresh);
         MeProfileSynchronizer.settings.setUserDisplayName(fresh.displayName);
         MeProfileSynchronizer.settings.setUserId(StudentId.fromServer(fresh.id));
      }

      @Override
      public void publishStudent(MeProfile fresh) {
         ((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).publishStudent(fresh);
      }

      @Override
      public void userInfoRefreshed() {
         ((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).userInfoRefreshed();
      }

      @Override
      public void deriveInterfaceLanguage() {
         MeProfileSynchronizer.deriveInterfaceLanguage();
      }

      @Override
      public Logger log() {
         return MeProfileSynchronizer.this.LOG;
      }
   }

   private static final class IdeRequests implements TaskSyncDecision.Requests {
      @Override
      public void tree(boolean courseChanged) {
         SynchronizeManager.getInstance().synchronizeTasksHard(courseChanged);
      }

      @Override
      public void statuses() {
         SynchronizeManager.getInstance().synchronizeTasks();
      }
   }
}
