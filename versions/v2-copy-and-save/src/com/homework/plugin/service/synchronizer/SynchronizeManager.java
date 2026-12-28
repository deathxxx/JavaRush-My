package com.homework.plugin.service.synchronizer;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.AuthenticationService;
import com.homework.plugin.service.CourseToolsNotice;
import com.homework.plugin.service.IdeaInterfaceService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PluginUpdateCheck;
import com.homework.plugin.service.PluginVersion;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.TaskGitRootsSync;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.AvatarFiles;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationActivationListener;
import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.IdeFrame;
import java.nio.file.Path;
import java.util.Date;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;

public final class SynchronizeManager {
   private AuthenticationService.AuthenticationListener interfaceLanguageListener;
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final TaskSynchronizer taskSynchronizer = new TaskSynchronizer();
   private final MeProfileSynchronizer meProfileSynchronizer = new MeProfileSynchronizer();
   private final SocialSynchronizer socialSynchronizer = new SocialSynchronizer();
   private ScheduledExecutorService meProfileSynchronizerTask = newProfileTimer();
   private volatile long lastUnreadCountersRequest = 0L;
   private static final long UNREAD_COUNTERS_GAP = 30000L;
   private volatile long lastTaskSynchronizationTime = 0L;
   private static final long PROFILE_PERIOD_SECONDS = 310L;
   private volatile long lastProfileSync = 0L;
   private volatile boolean profileEverArrived = false;
   private final long taskSynchronizationTimeGap = 30000L;
   private static SynchronizeManager instance;
   private static volatile boolean synchronizationStarted = false;
   private static boolean activationSubscribed = false;
   private static ScheduledExecutorService delayedTasks;

   private static ScheduledExecutorService newProfileTimer() {
      return PluginUnload.unloading() ? PluginUnload.DROPPED : PluginUnload.track(Executors.newSingleThreadScheduledExecutor(runnable -> {
         Thread thread = new Thread(runnable, "JavaRush profile synchronizer");
         thread.setDaemon(true);
         return thread;
      }));
   }

   private SynchronizeManager() {
   }

   public static SynchronizeManager getInstance() {
      if (instance == null) {
         instance = new SynchronizeManager();
      }

      return instance;
   }

   public void startSynchronizers() {
      if (!synchronizationStarted) {
         synchronizationStarted = true;
         if (this.meProfileSynchronizerTask.isShutdown()) {
            this.meProfileSynchronizerTask = newProfileTimer();
         }

         this.synchronizeAvatar();
         this.synchronizePluginVersion();
         this.synchronizeInterfaceLanguage();
         this.subscribeToWindowActivation();
         this.meProfileSynchronizerTask.scheduleAtFixedRate(this::periodicProfileSync, 15L, 310L, TimeUnit.SECONDS);
      }
   }

   private static synchronized ScheduledExecutorService delayed() {
      if (PluginUnload.unloading()) {
         return PluginUnload.DROPPED;
      }

      if (delayedTasks == null || delayedTasks.isShutdown()) {
         delayedTasks = PluginUnload.track(Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "JavaRush plugin delayed tasks");
            t.setDaemon(true);
            return t;
         }));
      }

      return delayedTasks;
   }

   public void stopSynchronizers() {
      this.meProfileSynchronizerTask.shutdown();
      synchronizationStarted = false;
   }

   public void refreshUnreadCountersForPopup() {
      long now = new Date().getTime();
      if (!SyncCooldown.expired(now, this.lastUnreadCountersRequest, 30000L)) {
         this.LOG
            .log(
               Level.INFO,
               "Unread counters request skipped: cooldown, " + SyncCooldown.remainingSeconds(now, this.lastUnreadCountersRequest, 30000L) + "s left"
            );
      } else {
         this.lastUnreadCountersRequest = now;
         this.socialSynchronizer.synchronizeUnreadMessagesAndNotifications();
      }
   }

   public void synchronizeMeProfile() {
      long mark = new Date().getTime();
      this.lastProfileSync = mark;
      this.meProfileSynchronizer.synchronizeMeProfile(mark);
   }

   void profileRequestFailed(long mark) {
      this.lastProfileSync = SyncCooldown.releaseIfMine(this.lastProfileSync, mark);
   }

   void profileArrived() {
      this.profileEverArrived = true;
   }

   private void periodicProfileSync() {
      survive(this::periodicProfileSyncOnce, this.LOG);
   }

   static void survive(Runnable task, Logger log) {
      try {
         task.run();
      } catch (ProcessCanceledException cancelled) {
         log.log(Level.INFO, "Periodic profile synchronization cancelled");
      } catch (Exception failure) {
         log.log(Level.SEVERE, "Periodic profile synchronization failed", failure);
      } catch (Error error) {
         log.log(Level.SEVERE, "Periodic profile synchronization failed", error);
         reportToPlatform(error);
      }
   }

   private static void reportToPlatform(Error error) {
      try {
         com.intellij.openapi.diagnostic.Logger.getInstance(SynchronizeManager.class).error("Periodic profile synchronization failed", error);
      } catch (Throwable var2) {
      }
   }

   private void periodicProfileSyncOnce() {
      boolean ranAtLeastOnce = this.profileEverArrived;
      if (!BackgroundSyncGate.allowPeriodic(ApplicationManager.getApplication().isActive(), ranAtLeastOnce)) {
         this.LOG.log(Level.INFO, "Periodic profile synchronization skipped: the IDE is not in focus");
      } else {
         if (!ranAtLeastOnce) {
            this.LOG
               .log(Level.INFO, "First profile synchronization of the session runs regardless of focus: it is the only place where a dead session is noticed");
         }

         this.synchronizeMeProfile();
      }
   }

   public void synchronizeTasks() {
      this.taskSynchronizer.synchronizeAllStatuses();
   }

   public void synchronizeTasksNow(String reason) {
      this.taskSynchronizer.synchronizeAllStatuses(reason, true);
   }

   private void subscribeToWindowActivation() {
      if (!activationSubscribed) {
         activationSubscribed = true;

         try {
            ApplicationManager.getApplication().getMessageBus().connect().subscribe(ApplicationActivationListener.TOPIC, new ApplicationActivationListener() {
               public void applicationActivated(@NotNull IdeFrame ideFrame) {
                  if (SynchronizeManager.synchronizationStarted) {
                     if (((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).isAuthenticated()) {
                        TaskGitRootsSync.windowActivated();
                        SynchronizeManager.this.taskSynchronizer.synchronizeAllStatuses("window activation");
                        if (BackgroundSyncGate.profileIsDueOnActivation(new Date().getTime(), SynchronizeManager.this.lastProfileSync, 310000L)) {
                           SynchronizeManager.this.LOG.log(Level.INFO, "Profile sync was skipped while the IDE was idle — catching up");
                           SynchronizeManager.this.synchronizeMeProfile();
                        }

                        if (BackgroundSyncGate.profileIsDueOnActivation(new Date().getTime(), SynchronizeManager.this.lastUnreadCountersRequest, 310000L)) {
                           SynchronizeManager.this.refreshUnreadCountersForPopup();
                        }
                     }
                  }
               }
            });
            this.LOG.log(Level.INFO, "Subscribed to IDE window activation: statuses will be refreshed on return");
         } catch (Throwable t) {
            this.LOG.log(Level.WARNING, "Cannot subscribe to IDE window activation", t);
            activationSubscribed = false;
         }
      }
   }

   public void synchronizeTasksAsync(Task currentTask) {
      Thread syncThread = new Thread(() -> this.taskSynchronizer.synchronizeTasksLight(currentTask), "Synchronize tasks thread");
      syncThread.start();
   }

   public void synchronizeTasksManually() {
      this.synchronizeTasksManually(null);
   }

   public void synchronizeTasksManually(Consumer<Boolean> whenDone) {
      long currentTime = new Date().getTime();
      this.lastTaskSynchronizationTime = currentTime;
      this.refreshProfileThenTasks(whenDone, currentTime);
   }

   private void done(Consumer<Boolean> whenDone, boolean succeeded) {
      if (whenDone != null) {
         ApplicationManager.getApplication().invokeLater(() -> whenDone.accept(succeeded), ModalityState.any(), PluginUnload.EXPIRED);
      }
   }

   private void refreshProfileThenTasks(Consumer<Boolean> whenDone, long myMark) {
      ApplicationManager.getApplication().executeOnPooledThread(() -> {
         try {
            MeProfile fresh = PluginHttpClient.getInstance().getUserInfoSync();
            ((PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class)).setMeProfile(fresh);
            MeProfileSynchronizer.deriveInterfaceLanguage();
         } catch (Throwable t) {
            this.LOG.log(Level.WARNING, "Cannot refresh the profile before manual synchronization", t);
         }

         boolean succeeded = false;

         try {
            succeeded = this.taskSynchronizer.synchronizeTasksBlocking(true);
            this.taskSynchronizer.synchronizeAllStatuses("manual refresh", true);
         } catch (Throwable t) {
            this.LOG.log(Level.WARNING, "Manual synchronization failed", t);
         } finally {
            if (!succeeded) {
               this.lastTaskSynchronizationTime = SyncCooldown.releaseIfMine(this.lastTaskSynchronizationTime, myMark);
            }

            this.done(whenDone, succeeded);
         }

         this.offerCourseProjectIfChanged();
      });
   }

   private void offerCourseProjectIfChanged() {
      ApplicationManager.getApplication().invokeLater(() -> {
         PluginProjectService projects = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
         Project current = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
         if (!projects.isCurrentProjectEqualToNeeded(current)) {
            this.LOG.log(Level.INFO, "Course project does not match the current course — offering to open it");
            projects.prepareProjectOrOfferToOpen();
         } else {
            projects.recheckCourseJdk(current);
            CourseToolsNotice.get().checkCourse(current);
         }
      }, PluginUnload.EXPIRED);
   }

   public void synchronizeTasksHard() {
      this.synchronizeTasksHard(false);
   }

   public void synchronizeTasksHard(boolean courseChanged) {
      if (courseChanged) {
         ApplicationManager.getApplication()
            .invokeLater(
               () -> ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getStatusIndex().clear(), PluginUnload.EXPIRED
            );
      }

      ApplicationManager.getApplication().executeOnPooledThread(() -> {
         this.taskSynchronizer.synchronizeTasksBlocking(true, courseChanged);
         if (courseChanged) {
            this.taskSynchronizer.synchronizeAllStatuses("course changed", true);
            this.offerCourseProjectIfChanged();
         }
      });
   }

   private void synchronizeAvatar() {
      if (((AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class)).isAuthenticated()) {
         delayed()
            .schedule(
               () -> {
                  PluginProjectService projectService = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
                  if (AvatarFiles.allPresent(
                     Path.of(projectService.getAvatarPathAsString()),
                     Path.of(projectService.getBigAvatarPathAsString()),
                     PluginImageUtil.SCALE_VARIANTS_STRINGS
                  )) {
                     this.LOG.log(Level.INFO, "User avatar is already on disk; it is not downloaded again");
                  } else {
                     String pictureUrl = ((PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class))
                        .getMeProfile()
                        .pictureUrl;
                     PluginImageUtil.downloadAndSaveUserAvatar(pictureUrl);
                  }
               },
               15L,
               TimeUnit.SECONDS
            );
      }
   }

   private void synchronizePluginVersion() {
      delayed()
         .schedule(
            () -> {
               PluginPropertiesService propertiesService = (PluginPropertiesService)ApplicationManager.getApplication()
                  .getService(PluginPropertiesService.class);
               String installed = PluginVersion.current();
               String available = PluginHttpClient.getInstance()
                  .latestPublishedVersion(propertiesService.getProperty("plugin.id"), ApplicationInfo.getInstance().getBuild().asString());
               if (PluginUpdateCheck.isNewer(available, installed)) {
                  this.LOG.log(Level.INFO, "Marketplace has a newer version: " + available + ", installed " + installed);
                  LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
                  PluginNotifications.offer(
                     localizer.getString("update.available.title"),
                     String.format(
                        localizer.getString("update.available"), propertiesService.getProperty("product.title"), propertiesService.getProperty("product.title")
                     ),
                     localizer.getString("update.open.plugins"),
                     () -> ((IdeaInterfaceService)ApplicationManager.getApplication().getService(IdeaInterfaceService.class)).openPluginsPage()
                  );
               }
            },
            25L,
            TimeUnit.SECONDS
         );
   }

   private void synchronizeInterfaceLanguage() {
      final AuthenticationService authService = (AuthenticationService)ApplicationManager.getApplication().getService(AuthenticationService.class);
      final LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      if (authService.isAuthenticated()) {
         localizer.setDefaultLanguage();
      } else {
         if (this.interfaceLanguageListener != null) {
            authService.removeAuthenticationListener(this.interfaceLanguageListener);
         }

         this.interfaceLanguageListener = new AuthenticationService.AuthenticationListener() {
            @Override
            public void completed() {
               localizer.setDefaultLanguage();
               authService.removeAuthenticationListener(this);
            }
         };
         authService.addAuthenticationListener(this.interfaceLanguageListener);
      }
   }
}
