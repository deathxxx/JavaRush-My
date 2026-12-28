package com.homework.plugin.service.lang;

import java.util.Locale;
import java.util.Objects;

public final class PathMask {
   public static final String SESSION_LOG = "{session}";
   private static final String ANY_DEPTH = "**";
   private final String text;
   private final String[] segments;
   private final boolean[] literal;
   private final boolean anywhere;
   private final boolean usesSessionLog;

   private PathMask(String text) {
      this.text = text;
      this.anywhere = !text.contains("/");
      String body = text.startsWith("/") ? text.substring(1) : text;
      this.segments = this.anywhere ? new String[]{"**", text} : body.split("/", -1);
      this.literal = new boolean[this.segments.length];
      boolean session = false;

      for (int i = 0; i < this.segments.length; i++) {
         String segment = this.segments[i];
         if (segment.isEmpty()) {
            throw new IllegalArgumentException("пустой сегмент в маске: " + text);
         }

         if (segment.contains("**") && !segment.equals("**")) {
            throw new IllegalArgumentException("** — только целым сегментом: " + text);
         }

         if ((segment.contains("{") || segment.contains("}")) && !segment.equals("{session}")) {
            throw new IllegalArgumentException("токен журнала — только целым сегментом {session}: " + text);
         }

         session |= segment.equals("{session}");
         this.literal[i] = segment.indexOf(42) < 0 && segment.indexOf(63) < 0;
      }

      if (this.anywhere && this.segments[1].equals("**")) {
         throw new IllegalArgumentException("маска из одного ** ничего не называет: " + text);
      }

      this.usesSessionLog = session;
   }

   public static PathMask of(String text) {
      Objects.requireNonNull(text, "mask");
      if (text.isBlank() || !text.equals(text.toLowerCase(Locale.ROOT)) || text.contains("\\")) {
         throw new IllegalArgumentException("маска — непустая, строчными, через /: " + text);
      } else if (text.contains("/") && !text.startsWith("/") && !text.startsWith("**/")) {
         throw new IllegalArgumentException("маска с / — от корня (/…) или на любой глубине (**/…): " + text);
      } else {
         return new PathMask(text);
      }
   }

   public String text() {
      return this.text;
   }

   public boolean anywhere() {
      return this.anywhere;
   }

   public boolean usesSessionLog() {
      return this.usesSessionLog;
   }

   public boolean matches(String[] lowered, int length, String loweredSessionLog) {
      return !this.anywhere
         ? this.matchFrom(0, lowered, 0, length, loweredSessionLog)
         : length >= 1 && this.segmentMatches(1, lowered[length - 1], loweredSessionLog);
   }

   public boolean matches(String[] lowered, String loweredSessionLog) {
      return this.matches(lowered, lowered.length, loweredSessionLog);
   }

   public boolean lastSegmentMatches(String loweredName, String loweredSessionLog) {
      return this.segmentMatches(this.segments.length - 1, loweredName, loweredSessionLog);
   }

   private boolean matchFrom(int p, String[] path, int s, int length, String session) {
      if (p == this.segments.length) {
         return s == length;
      }

      if (this.segments[p].equals("**")) {
         if (p == this.segments.length - 1) {
            return length - s >= 1;
         }

         for (int k = s; k <= length; k++) {
            if (this.matchFrom(p + 1, path, k, length, session)) {
               return true;
            }
         }

         return false;
      } else {
         return s < length && this.segmentMatches(p, path[s], session) && this.matchFrom(p + 1, path, s + 1, length, session);
      }
   }

   private boolean segmentMatches(int p, String value, String session) {
      String pattern = this.segments[p];
      if (!pattern.equals("{session}")) {
         return this.literal[p] ? pattern.equals(value) : wildcard(pattern, value);
      } else {
         return session != null && session.equals(value);
      }
   }

   static boolean wildcard(String pattern, String value) {
      int p = 0;
      int v = 0;
      int star = -1;
      int resume = 0;

      while (v < value.length()) {
         if (p >= pattern.length() || pattern.charAt(p) != '?' && pattern.charAt(p) != value.charAt(v)) {
            if (p < pattern.length() && pattern.charAt(p) == '*') {
               star = p++;
               resume = v;
            } else {
               if (star < 0) {
                  return false;
               }

               p = star + 1;
               v = ++resume;
            }
         } else {
            p++;
            v++;
         }
      }

      while (p < pattern.length() && pattern.charAt(p) == '*') {
         p++;
      }

      return p == pattern.length();
   }

   @Override
   public boolean equals(Object other) {
      return other instanceof PathMask mask && mask.text.equals(this.text);
   }

   @Override
   public int hashCode() {
      return this.text.hashCode();
   }

   @Override
   public String toString() {
      return this.text;
   }
}
