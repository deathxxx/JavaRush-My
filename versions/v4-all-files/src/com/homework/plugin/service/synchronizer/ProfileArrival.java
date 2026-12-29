package com.homework.plugin.service.synchronizer;

import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.client.dto.user.PremiumStatusName;
import com.homework.plugin.util.StudentId;
import java.util.logging.Level;
import java.util.logging.Logger;

final class ProfileArrival {
   private ProfileArrival() {
   }

   static void apply(MeProfile meProfile, ProfileArrival.Effects effects) {
      MeProfile savedProfile = effects.savedProfile();
      String pictureUrl = savedProfile == null ? null : savedProfile.pictureUrl;
      String savedPremium = PremiumStatusName.asSent(savedProfile);
      boolean premiumChanged = PremiumChange.shouldForgetGames(savedPremium, PremiumStatusName.asSent(meProfile));
      if (premiumChanged) {
         effects.log()
            .log(
               Level.INFO,
               "Premium status changed from "
                  + savedPremium
                  + " to "
                  + PremiumStatusName.asSent(meProfile)
                  + "; the games section cache is dropped and the task tree is requested again"
            );
         effects.forgetGamesSection();
         effects.forgetTaskDetails(StudentId.fromServer(meProfile.id));
      }

      effects.synchronizeTasks(TaskSyncDecision.decide(savedProfile, meProfile, effects.treeHasTasks(), premiumChanged, effects.treeOnScreen()));
      if (meProfile.pictureUrl != null && !meProfile.pictureUrl.equals(pictureUrl)) {
         effects.downloadAvatar(meProfile.pictureUrl);
      }

      effects.remember(meProfile);
      effects.publishStudent(meProfile);
      effects.userInfoRefreshed();
      effects.deriveInterfaceLanguage();
   }

   interface Effects {
      MeProfile savedProfile();

      boolean treeHasTasks();

      boolean treeOnScreen();

      void forgetGamesSection();

      void forgetTaskDetails(String var1);

      void synchronizeTasks(TaskSyncDecision.Kind var1);

      void downloadAvatar(String var1);

      void remember(MeProfile var1);

      void publishStudent(MeProfile var1);

      void userInfoRefreshed();

      void deriveInterfaceLanguage();

      Logger log();
   }
}
