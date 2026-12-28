package com.homework.plugin.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpHeaders;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.BodySubscribers;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.zip.GZIPInputStream;

public final class HttpCompression {
   public static final String ACCEPT_ENCODING = "gzip";
   private static final int MAGIC_FIRST = 31;
   private static final int MAGIC_SECOND = 139;

   private HttpCompression() {
   }

   public static boolean saysGzip(String contentEncoding) {
      return contentEncoding != null && contentEncoding.toLowerCase(Locale.ROOT).contains("gzip");
   }

   public static boolean looksGzipped(byte[] body) {
      return body != null && body.length >= 2 && (body[0] & 255) == 31 && (body[1] & 255) == 139;
   }

   public static byte[] decode(String contentEncoding, byte[] body) throws IOException {
      if (saysGzip(contentEncoding) && looksGzipped(body)) {
         try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(body))) {
            return in.readAllBytes();
         }
      } else {
         return body;
      }
   }

   public static Charset charsetOf(String contentType) {
      if (contentType == null) {
         return StandardCharsets.UTF_8;
      }

      for (String part : contentType.split(";")) {
         String piece = part.trim();
         if (piece.toLowerCase(Locale.ROOT).startsWith("charset=")) {
            String name = piece.substring("charset=".length()).trim();
            if (name.startsWith("\"") && name.endsWith("\"") && name.length() > 1) {
               name = name.substring(1, name.length() - 1);
            }

            try {
               return Charset.forName(name);
            } catch (IllegalArgumentException e) {
               return StandardCharsets.UTF_8;
            }
         }
      }

      return StandardCharsets.UTF_8;
   }

   public static BodyHandler<String> stringBody() {
      return responseInfo -> BodySubscribers.mapping(
         BodySubscribers.ofByteArray(), bytes -> new String(unwrap(responseInfo.headers(), bytes), charsetOf(header(responseInfo.headers(), "content-type")))
      );
   }

   private static byte[] unwrap(HttpHeaders headers, byte[] bytes) {
      try {
         return decode(header(headers, "content-encoding"), bytes);
      } catch (IOException e) {
         throw new UncheckedIOException("Cannot decompress the response body announced as gzip", e);
      }
   }

   private static String header(HttpHeaders headers, String name) {
      Optional<String> value = headers.firstValue(name);
      return value.orElse(null);
   }
}
