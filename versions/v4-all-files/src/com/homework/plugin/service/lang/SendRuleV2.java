package com.homework.plugin.service.lang;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

public final class SendRuleV2 {
   public static final long MAX_BINARY = 1048576L;
   public static final long BINARY_BUDGET = 6291456L;
   static final int PROBE = 8192;
   public static final String WRITE_TEMP_PREFIX = ".jr-write-";
   static final SubmitSet.Rule CLOSED_LIST = SubmitSet.Rule.of("~$*", ".~lock.*#", ".ds_store", "thumbs.db", "desktop.ini", ".jr-write-*");
   static final SubmitSet.Rule PRIVATE = SubmitSet.Rule.of("**/.claude/settings.local.json", ".claude.json", ".env");

   private SendRuleV2() {
   }

   static boolean closedList(String[] lowered, SubmitSet set) {
      String last = lowered[lowered.length - 1];
      return CLOSED_LIST.matches(lowered, null)
         || SubmitSet.EDITOR_LEFTOVERS.matches(new String[]{last}, null)
         || PRIVATE.matches(lowered, null) && !set.sendable(lowered);
   }

   public static boolean isWriteTemporary(String fileName) {
      return fileName != null && fileName.toLowerCase(Locale.ROOT).startsWith(".jr-write-");
   }

   static boolean badName(List<String> segments) {
      for (String segment : segments) {
         if (TaskPathRule.notCreatableOnWindows(segment)) {
            return true;
         }
      }

      return false;
   }

   public static SendRuleV2.Kind kind(byte[] bytes, boolean whole) {
      return !utf16Bom(bytes) && !EntryPointBinaries.strictUtf8(bytes, whole) ? SendRuleV2.Kind.BINARY : SendRuleV2.Kind.TEXT;
   }

   static boolean utf16Bom(byte[] bytes) {
      if (bytes != null && bytes.length >= 2) {
         int b0 = bytes[0] & 255;
         int b1 = bytes[1] & 255;
         return b0 == 255 && b1 == 254 ? bytes.length < 4 || bytes[2] != 0 || bytes[3] != 0 : b0 == 254 && b1 == 255;
      } else {
         return false;
      }
   }

   static boolean textPicture(String fileName, byte[] content) {
      if (fileName != null && content != null && content.length >= 8) {
         int dot = fileName.lastIndexOf(46);
         if (dot >= 0 && TaskFileBytes.V1_DOUBLE_BASE64.contains(fileName.substring(dot + 1).toLowerCase(Locale.ROOT))) {
            String text = new String(content, StandardCharsets.ISO_8859_1).stripTrailing();

            byte[] decoded;
            try {
               decoded = Base64.getDecoder().decode(text);
            } catch (IllegalArgumentException notBase64) {
               return false;
            }

            return !Base64.getEncoder().encodeToString(decoded).equals(text) ? false : isPictureOrVideo(decoded);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static boolean isPictureOrVideo(byte[] b) {
      if (b.length >= 8 && (b[0] & 255) == 137 && b[1] == 80 && b[2] == 78 && b[3] == 71 && b[4] == 13 && b[5] == 10 && b[6] == 26 && b[7] == 10) {
         return true;
      } else if (b.length >= 3 && (b[0] & 255) == 255 && (b[1] & 255) == 216 && (b[2] & 255) == 255) {
         return true;
      } else if (b.length >= 6 && b[0] == 71 && b[1] == 73 && b[2] == 70 && b[3] == 56 && (b[4] == 55 || b[4] == 57) && b[5] == 97) {
         return true;
      } else {
         boolean riff = b.length >= 12 && b[0] == 82 && b[1] == 73 && b[2] == 70 && b[3] == 70;
         if (riff && b[8] == 87 && b[9] == 69 && b[10] == 66 && b[11] == 80) {
            return true;
         } else if (riff && b[8] == 65 && b[9] == 86 && b[10] == 73 && b[11] == 32) {
            return true;
         } else {
            return b.length >= 8 && b[4] == 102 && b[5] == 116 && b[6] == 121 && b[7] == 112
               ? true
               : b.length >= 4 && (b[0] & 255) == 26 && (b[1] & 255) == 69 && (b[2] & 255) == 223 && (b[3] & 255) == 163;
         }
      }
   }

   static String pairKey(String relativePath) {
      return Normalizer.normalize(relativePath, Form.NFC).toLowerCase(Locale.ROOT);
   }

   public enum Kind {
      TEXT,
      BINARY;
   }
}
