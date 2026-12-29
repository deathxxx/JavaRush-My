package com.homework.plugin.service;

import java.util.OptionalInt;

public final class SocialService {
   private OptionalInt unreadMessagesCount = OptionalInt.empty();
   private OptionalInt unreadNotificationsCount = OptionalInt.empty();

   public boolean hasUnreadMessages() {
      return this.unreadMessagesCount.orElse(0) != 0;
   }

   public boolean hasUnreadNotifications() {
      return this.unreadNotificationsCount.orElse(0) != 0;
   }

   public int getUnreadMessagesCount() {
      return this.unreadMessagesCount.orElse(0);
   }

   public void setUnreadMessagesCount(OptionalInt unreadMessagesCount) {
      this.unreadMessagesCount = unreadMessagesCount == null ? OptionalInt.empty() : unreadMessagesCount;
   }

   public void hideUnreadMessagesCount() {
      this.unreadMessagesCount = OptionalInt.empty();
   }

   public int getUnreadNotificationsCount() {
      return this.unreadNotificationsCount.orElse(0);
   }

   public void setUnreadNotificationsCount(OptionalInt unreadNotificationsCount) {
      this.unreadNotificationsCount = unreadNotificationsCount == null ? OptionalInt.empty() : unreadNotificationsCount;
   }

   public void hideUnreadNotificationsCount() {
      this.unreadNotificationsCount = OptionalInt.empty();
   }
}
