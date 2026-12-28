package com.homework.plugin.client;

public final class SessionCookieMatcher {
   private SessionCookieMatcher() {
   }

   public static boolean isOurs(String cookieDomain, String requestHost, String configured) {
      String cookieHost = hostOf(cookieDomain);
      if (cookieHost.isEmpty()) {
         cookieHost = hostOf(requestHost);
      }

      String ourHost = hostOf(configured);
      return !cookieHost.isEmpty() && cookieHost.equalsIgnoreCase(ourHost);
   }

   static String hostOf(String value) {
      if (value == null) {
         return "";
      }

      String host = value.trim();
      int scheme = host.indexOf("//");
      if (scheme >= 0) {
         host = host.substring(scheme + 2);
      }

      int path = host.indexOf(47);
      if (path >= 0) {
         host = host.substring(0, path);
      }

      int port = host.lastIndexOf(58);
      if (port >= 0) {
         host = host.substring(0, port);
      }

      if (host.startsWith(".")) {
         host = host.substring(1);
      }

      return host;
   }
}
