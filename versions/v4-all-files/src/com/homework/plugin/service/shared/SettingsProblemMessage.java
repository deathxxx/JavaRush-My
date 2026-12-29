package com.homework.plugin.service.shared;

public final class SettingsProblemMessage {
   public static final String BROKEN_WITH_BACKUP = "settings.file.broken";
   public static final String BROKEN_WITHOUT_BACKUP = "settings.file.broken.nobackup";
   public static final String DENIED = "settings.file.denied";

   private SettingsProblemMessage() {
   }

   public static String keyFor(SettingsReadResult result) {
      if (result instanceof SettingsReadResult.Broken broken) {
         return broken.backup() == null ? "settings.file.broken.nobackup" : "settings.file.broken";
      } else {
         return result instanceof SettingsReadResult.Denied ? "settings.file.denied" : null;
      }
   }
}
