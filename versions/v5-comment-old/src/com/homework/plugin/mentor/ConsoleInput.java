package com.homework.plugin.mentor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class ConsoleInput {
   static final int PROMPT_LIMIT = 1000;

   private ConsoleInput() {
   }

   public static String promptAfter(String prompt, String text) {
      if (text != null && !text.isEmpty()) {
         int newline = Math.max(text.lastIndexOf(10), text.lastIndexOf(13));
         String next = newline >= 0 ? text.substring(newline + 1) : (prompt == null ? "" : prompt) + text;
         return next.length() > 1000 ? next.substring(next.length() - 1000) : next;
      } else {
         return prompt;
      }
   }

   public static List<String> linesEntered(CharSequence document, int count) {
      List<String> lines = new ArrayList<>();
      if (document != null && count > 0) {
         int end = lastIndexOf(document, '\n', document.length() - 1);

         while (end >= 0 && lines.size() < count) {
            int start = lastIndexOf(document, '\n', end - 1) + 1;
            lines.add(0, document.subSequence(start, end).toString().replace("\r", ""));
            end = start - 1;
         }

         return lines;
      } else {
         return lines;
      }
   }

   public static String typed(String line, String prompt) {
      if (line == null) {
         return "";
      } else if (prompt != null && !prompt.isEmpty()) {
         int at = line.indexOf(prompt);
         return at >= 0 ? line.substring(at + prompt.length()) : line;
      } else {
         return line;
      }
   }

   public static String tailForMatch(String text) {
      if (text == null) {
         return "";
      }

      String trimmed = text.stripTrailing();
      return trimmed.length() > 40 ? trimmed.substring(trimmed.length() - 40) : trimmed;
   }

   public static String pending(CharSequence document, String prompt) {
      if (document != null && document.length() != 0) {
         int start = lastIndexOf(document, '\n', document.length() - 1) + 1;
         String line = document.subSequence(start, document.length()).toString().replace("\r", "");
         return prompt != null && prompt.startsWith(line) ? "" : typed(line, prompt);
      } else {
         return "";
      }
   }

   public static String normalize(String text) {
      String lines = text == null ? "" : text.replace("\r\n", "\n").replace('\r', '\n');
      return lines.endsWith("\n") ? lines : lines + "\n";
   }

   public static int newlines(CharSequence text) {
      int n = 0;

      for (int i = 0; text != null && i < text.length(); i++) {
         if (text.charAt(i) == '\n') {
            n++;
         }
      }

      return n;
   }

   public static List<String> linesOf(String normalized) {
      List<String> lines = new ArrayList<>(List.of(normalized.split("\n", -1)));
      lines.remove(lines.size() - 1);
      return lines;
   }

   private static int lastIndexOf(CharSequence text, char c, int from) {
      for (int i = Math.min(from, text.length() - 1); i >= 0; i--) {
         if (text.charAt(i) == c) {
            return i;
         }
      }

      return -1;
   }

   public static final class Log {
      private final List<RunRecord.Input> lines = new ArrayList<>();
      private long chars;
      private boolean truncated;

      public synchronized void add(Instant at, String by, String text) {
         String line = text == null ? "" : text;
         if (!this.truncated && this.chars + line.length() <= 65536L) {
            this.chars = this.chars + line.length();
            this.lines.add(new RunRecord.Input(at, by, line));
         } else {
            this.truncated = true;
         }
      }

      public synchronized List<RunRecord.Input> lines() {
         return List.copyOf(this.lines);
      }

      public synchronized boolean truncated() {
         return this.truncated;
      }
   }
}
