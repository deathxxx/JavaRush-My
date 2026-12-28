package com.homework.plugin.popup.condition;

import com.homework.plugin.client.ServerEnum;
import com.homework.plugin.client.dto.user.ProfessionInfo;

public final class ProfessionChange {
   private ProfessionChange() {
   }

   public static boolean differs(ProfessionInfo fresh, ProfessionInfo saved) {
      return ServerEnum.orDefault(fresh, ProfessionInfo.UNKNOWN) != ServerEnum.orDefault(saved, ProfessionInfo.UNKNOWN);
   }
}
