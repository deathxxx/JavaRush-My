package com.homework.plugin.client;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

public final class LinkUrl {
   private static final Set<String> LOOPBACK = Set.of("127.0.0.1", "localhost", "[::1]");

   private LinkUrl() {
   }

   public static boolean fetchable(String url) {
      if (url != null && !url.isBlank()) {
         URI uri;
         try {
            uri = new URI(url.trim());
         } catch (URISyntaxException notUri) {
            return false;
         }

         String scheme = uri.getScheme();
         String host = uri.getHost();
         if (scheme != null && host != null && !host.isEmpty() && uri.getRawUserInfo() == null && !uri.isOpaque()) {
            String lowerScheme = scheme.toLowerCase(Locale.ROOT);
            return lowerScheme.equals("https") ? true : lowerScheme.equals("http") && LOOPBACK.contains(host.toLowerCase(Locale.ROOT));
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
