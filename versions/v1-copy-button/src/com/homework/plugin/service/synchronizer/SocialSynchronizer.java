package com.homework.plugin.service.synchronizer;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.SocialService;
import com.homework.plugin.util.SafeCallback;
import com.intellij.openapi.application.ApplicationManager;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SocialSynchronizer {
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final SocialService socialService = (SocialService)ApplicationManager.getApplication().getService(SocialService.class);

   public void synchronizeUnreadMessagesAndNotifications() {
      this.synchronizeUnreadMessages();
      this.synchronizeUnreadNotifications();
   }

   public void synchronizeUnreadMessages() {
      PluginHttpClient.getInstance().getUnreadMessagesCount().whenComplete(SafeCallback.guarded("unread messages count", this.LOG, (count, throwable) -> {
         if (Objects.nonNull(throwable)) {
            this.LOG.log(Level.WARNING, "Unread messages count is not available: " + throwable.getMessage());
            this.socialService.hideUnreadMessagesCount();
         } else {
            this.socialService.setUnreadMessagesCount(count);
         }
      }));
   }

   public void synchronizeUnreadNotifications() {
      PluginHttpClient.getInstance()
         .getUnreadNotificationsCount()
         .whenComplete(SafeCallback.guarded("unread notifications count", this.LOG, (count, throwable) -> {
            if (Objects.nonNull(throwable)) {
               this.LOG.log(Level.WARNING, "Unread notifications count is not available: " + throwable.getMessage());
               this.socialService.hideUnreadNotificationsCount();
            } else {
               this.socialService.setUnreadNotificationsCount(count);
            }
         }));
   }
}
