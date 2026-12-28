package com.homework.plugin.service.shared;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.client.dto.user.ProfessionName;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.StudentId;
import com.intellij.openapi.application.ApplicationManager;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class SharedSettingsPublisher {
   private final ExecutorService writer = PluginUnload.trackDraining(Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "JavaRush shared settings writer");
      thread.setDaemon(true);
      return thread;
   }));

   private SharedSettingsFile file() {
      return SharedFiles.settings();
   }

   public Future<?> publish(Map<String, String> changes) {
      Map<String, String> copy = new LinkedHashMap<>(changes);
      return this.writer.submit(() -> {
         try {
            if (!this.isOurFile()) {
               return;
            }

            this.file().patchIfChanged(copy);
         } catch (RuntimeException var3) {
         }
      });
   }

   public void publishStudent(MeProfile profile) {
      Map<String, String> fields = studentFields(profile);
      String userId = StudentId.fromServer(profile.id);
      this.writer.submit(() -> {
         try {
            if (!this.isOurFile()) {
               return;
            }

            String previousUserId = this.file().read() instanceof SettingsReadResult.Ok ok ? SharedSettings.get(ok.settings(), "userId") : null;
            Map<String, String> toWrite = new LinkedHashMap<>(fields);
            if (StudentSwitch.isAnotherStudent(previousUserId, userId)) {
               toWrite.putAll(StudentSwitch.fieldsToClear());
            }

            this.file().patchIfChanged(toWrite);
         } catch (RuntimeException var6) {
         }
      });
   }

   static Map<String, String> studentFields(String userId, String userName, String profession, String contentLanguage) {
      Map<String, String> fields = new LinkedHashMap<>();
      fields.put("userId", blankToNull(userId));
      fields.put("userName", blankToNull(userName));
      fields.put("currentProfession", knownOrNull(profession));
      fields.put("contentLanguage", knownOrNull(contentLanguage));
      return fields;
   }

   public void publishSession(String jsessionId) {
      Map<String, String> fields = new LinkedHashMap<>();
      fields.put("jsessionId", blankToNull(jsessionId));
      this.publish(fields);
   }

   public void forgetSession() {
      this.publishSession(null);
   }

   public Future<?> forgetLogin() {
      return this.publish(logoutFields());
   }

   static Map<String, String> logoutFields() {
      Map<String, String> fields = new LinkedHashMap<>();
      fields.put("jsessionId", null);
      fields.put("secretKey", null);
      return fields;
   }

   public void publishSecretKey(String secretKey) {
      Map<String, String> fields = new LinkedHashMap<>();
      fields.put("secretKey", blankToNull(secretKey));
      this.publish(fields);
   }

   private static String blankToNull(String value) {
      return StudentId.normalize(value);
   }

   private static String knownOrNull(String enumName) {
      String value = blankToNull(enumName);
      return "UNKNOWN".equals(value) ? null : value;
   }

   private boolean isOurFile() {
      SettingsReadResult result = this.file().read();
      if (result instanceof SettingsReadResult.Ok ok) {
         ObjectNode settings = ok.settings();
         String apiUrl = SharedSettings.get(settings, "apiUrl");
         if (apiUrl == null) {
            return true;
         }

         String productHost = ((PlatformAddressService)ApplicationManager.getApplication().getService(PlatformAddressService.class)).productHost();
         String host = PlatformAddress.hostOf(apiUrl.toLowerCase(Locale.ROOT));
         return PlatformAddress.isLoopback(host) || PlatformAddress.isOurBrand(host, productHost);
      } else {
         return result instanceof SettingsReadResult.Missing;
      }
   }

   static Map<String, String> studentFields(MeProfile profile) {
      return studentFields(StudentId.fromServer(profile.id), profile.displayName, ProfessionName.of(profile), String.valueOf(profile.contentLanguage));
   }
}
