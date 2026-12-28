package com.homework.plugin.service.shared;

import java.util.Locale;

public final class PlatformAddress {
   private PlatformAddress() {
   }

   public static String choose(String fromFile, String productHost) {
      String fallback = "https://" + trimSlashes(productHost);
      if (fromFile != null && !fromFile.trim().isEmpty()) {
         String candidate = trimSlashes(fromFile.trim());
         return !isAcceptable(candidate, productHost) ? fallback : candidate;
      } else {
         return fallback;
      }
   }

   static boolean isAcceptable(String address, String productHost) {
      String lower = address.toLowerCase(Locale.ROOT);
      boolean secure = lower.startsWith("https://");
      boolean plain = lower.startsWith("http://");
      if (!secure && !plain) {
         return false;
      } else {
         String host = hostOf(lower);
         if (host.isEmpty()) {
            return false;
         } else {
            return isLoopback(host) ? true : secure && isOurBrand(host, productHost);
         }
      }
   }

   public static boolean isOurBrand(String host, String productHost) {
      String ours = withoutPort(hostOf(productHost == null ? "" : productHost.toLowerCase(Locale.ROOT)));
      String bare = withoutPort(host);
      return ours.isEmpty() ? false : bare.equals(ours) || bare.endsWith("." + ours);
   }

   static String withoutPort(String host) {
      if (host.startsWith("[")) {
         int close = host.indexOf(93);
         return close >= 0 ? host.substring(0, close + 1) : host;
      } else {
         int port = host.lastIndexOf(58);
         return port >= 0 ? host.substring(0, port) : host;
      }
   }

   public static boolean isLoopback(String host) {
      String bare = host;
      int port = bare.lastIndexOf(58);
      if (port >= 0) {
         bare = bare.substring(0, port);
      }

      return bare.equals("127.0.0.1") || bare.equals("localhost") || bare.equals("[::1]");
   }

   public static String hostOf(String address) {
      String rest = address;
      int scheme = rest.indexOf("//");
      if (scheme >= 0) {
         rest = rest.substring(scheme + 2);
      }

      int path = rest.indexOf(47);
      if (path >= 0) {
         rest = rest.substring(0, path);
      }

      return rest;
   }

   private static String trimSlashes(String value) {
      if (value == null) {
         return "";
      }

      String result = value.trim();

      while (result.endsWith("/")) {
         result = result.substring(0, result.length() - 1);
      }

      return result;
   }
}
