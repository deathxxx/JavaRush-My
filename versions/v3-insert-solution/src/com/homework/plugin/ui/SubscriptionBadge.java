package com.homework.plugin.ui;

import com.homework.plugin.client.dto.user.MePremiumStatus;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.client.dto.user.PremiumStatusName;

public enum SubscriptionBadge {
   NONE,
   PREMIUM,
   PREMIUM_PRO,
   MENTOR,
   MENTOR_PRO,
   UNIV_BASE,
   UNIV_STANDARD,
   UNIV_PRO;

   public static SubscriptionBadge of(MePremiumStatus status) {
      if (status == null) {
         return NONE;
      }

      return switch (status) {
         case FREE, UNKNOWN -> NONE;
         case PREMIUM_PRO -> PREMIUM_PRO;
         case PREMIUM_MENTOR, JR15_PREMIUM_MENTOR_PLUS, JR15_PREMIUM_MENTOR -> MENTOR;
         case PREMIUM_MENTOR_PRO -> MENTOR_PRO;
         case PREMIUM_UNIV_BASE -> UNIV_BASE;
         case PREMIUM_UNIV_STANDARD -> UNIV_STANDARD;
         case PREMIUM_UNIV_PRO -> UNIV_PRO;
         default -> PREMIUM;
      };
   }

   public static SubscriptionBadge of(MeProfile profile) {
      if (profile == null) {
         return NONE;
      } else if (profile.premiumStatus != null) {
         return of(profile.premiumStatus);
      } else {
         return PremiumStatusName.paidByName(PremiumStatusName.asSent(profile)) ? PREMIUM : NONE;
      }
   }
}
