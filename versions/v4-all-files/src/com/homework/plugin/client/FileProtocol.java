package com.homework.plugin.client;

public final class FileProtocol {
   public static final String PROPERTY = "javarush.plugin.file-protocol-v2";
   static final boolean DEFAULT_ON = true;
   static final String VERSION_PARAMETER = "file_protocol_version=2";

   private FileProtocol() {
   }

   public static boolean isEnabled() {
      return isEnabled(System.getProperty("javarush.plugin.file-protocol-v2"));
   }

   static boolean isEnabled(String value) {
      return value == null ? true : Boolean.parseBoolean(value.trim());
   }

   public static boolean asksV2OnFiles() {
      return isEnabled();
   }

   static String withVersion(String url, boolean askV2) {
      return askV2 ? url + "?file_protocol_version=2" : url;
   }
}
