package com.homework.plugin.service.lang;

import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import org.apache.commons.codec.binary.Base64;

public final class TaskFileBytes {
   static final Set<String> V1_DOUBLE_BASE64 = Set.of("jpg", "jpeg", "png", "gif", "webp", "mp4", "mov", "avi", "mkv", "webm");

   private TaskFileBytes() {
   }

   public static byte[] decodeV1(Path target, String content) {
      Base64 base64 = new Base64();
      return isDoubleBase64V1(target) ? base64.decode(base64.decode(content)) : base64.decode(content);
   }

   static boolean isDoubleBase64V1(Path file) {
      String name = file.getFileName().toString();
      int dotIndex = name.lastIndexOf(46);
      String extension = dotIndex == -1 ? "" : name.substring(dotIndex + 1);
      return V1_DOUBLE_BASE64.contains(extension);
   }

   public static byte[] decodeV2(String content) {
      return java.util.Base64.getDecoder().decode(content);
   }

   public static String sha256(byte[] bytes) {
      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
      } catch (NoSuchAlgorithmException absent) {
         throw new IllegalStateException(absent);
      }
   }

   public static boolean matches(byte[] bytes, long size, String sha256) {
      return bytes != null && sha256 != null && bytes.length == size && sha256(bytes).equalsIgnoreCase(sha256);
   }
}
