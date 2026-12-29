package com.homework.plugin.northpanel;

import com.homework.plugin.client.dto.user.ProfessionInfo;

public final class CourseButtons {
   private CourseButtons() {
   }

   public static boolean omitsRun(ProfessionInfo profession) {
      return profession == ProfessionInfo.DOCKER
         || profession == ProfessionInfo.SQL
         || profession == ProfessionInfo.GO
         || profession == ProfessionInfo.SWIFT
         || profession == ProfessionInfo.KOTLIN;
   }

   public static boolean isFrontEnd(ProfessionInfo profession) {
      return profession == ProfessionInfo.FRONTEND_FULLSTACK || profession == ProfessionInfo.CHATGPT_APPS || profession == ProfessionInfo.FRONTEND;
   }
}
