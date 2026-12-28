package com.homework.plugin.ui;

import com.homework.plugin.task.Teacher;
import java.util.Locale;
import java.util.Set;

public final class TeacherImageSource {
   private static final Set<Teacher> IN_RESOURCES = Set.of(
      Teacher.AMIGO, Teacher.BENDER, Teacher.LEELA, Teacher.HERMES, Teacher.ZOIDBERG, Teacher.FRY, Teacher.ZAPP, Teacher.EMY, Teacher.PROFESSOR
   );

   private TeacherImageSource() {
   }

   public static boolean inResources(Teacher teacher) {
      return teacher != null && IN_RESOURCES.contains(teacher);
   }

   public static boolean isFetchable(Teacher teacher) {
      return teacher != null && teacher != Teacher.UNKNOWN && !inResources(teacher);
   }

   public static String remoteUrl(Teacher teacher, String baseUrl) {
      if (!isFetchable(teacher)) {
         return null;
      }

      if (baseUrl != null && !baseUrl.isBlank()) {
         String host = baseUrl.trim();

         while (host.endsWith("/")) {
            host = host.substring(0, host.length() - 1);
         }

         return host.isEmpty() ? null : host + "/images/" + teacher.name().toLowerCase(Locale.ROOT) + ".png";
      } else {
         return null;
      }
   }

   public static String cacheName(Teacher teacher) {
      return teacher == null ? null : teacher.name().toLowerCase(Locale.ROOT);
   }
}
