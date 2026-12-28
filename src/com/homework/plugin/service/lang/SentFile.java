package com.homework.plugin.service.lang;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public record SentFile(String path, String sha256) {
   public static SentFile of(String relative, byte[] bytes) {
      return new SentFile(relative.replace('\\', '/'), sha256(bytes));
   }

   static String sha256(byte[] bytes) {
      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
      } catch (NoSuchAlgorithmException e) {
         throw new IllegalStateException(e);
      }
   }
}
