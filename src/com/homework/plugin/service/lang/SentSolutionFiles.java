package com.homework.plugin.service.lang;

import com.intellij.openapi.util.io.FileTooBigException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public final class SentSolutionFiles {
   static final long CONTENT_LIMIT = 20971520L;

   private SentSolutionFiles() {
   }

   public static byte[] contentToSend(SolutionFileFilter.Profile profile, Path file, SentSolutionFiles.VfsContent viaVfs) throws IOException {
      return SolutionFileFilter.setOf(profile).readsFromDisk() ? utf16WithBomToUtf8(readRegularFile(file, 20971520L)) : viaVfs.read(file);
   }

   static byte[] signedBytes(SolutionFileFilter.Profile profile, Path file, byte[] sent, byte[] raw) {
      if (!SolutionFileFilter.setOf(profile).readsFromDisk()) {
         return sent;
      }

      if (raw != null) {
         return raw;
      }

      try {
         return Files.size(file) == sent.length ? sent : readRegularFile(file, 20971520L);
      } catch (IOException | RuntimeException e) {
         return sent;
      }
   }

   static byte[] readRegularFile(Path file, long limit) throws IOException {
      if (!Files.isRegularFile(file)) {
         if (!Files.exists(file)) {
            throw new NoSuchFileException(file.toString());
         } else {
            throw new NoSuchFileException(file.toString(), null, "Not a file");
         }
      } else {
         long size = Files.size(file);
         if (size > limit) {
            throw new FileTooBigException("File " + file.toAbsolutePath() + " is too large (=" + size + " b)");
         } else {
            return Files.readAllBytes(file);
         }
      }
   }

   public static <T> List<T> inSendingOrder(SolutionFileFilter.Profile profile, List<T> items, List<String> relativePaths, String sessionLogDirectory) {
      return SolutionFileFilter.setOf(profile).inSendingOrder(items, relativePaths, sessionLogDirectory);
   }

   static byte[] utf16WithBomToUtf8(byte[] bytes) {
      if (bytes != null && bytes.length >= 2) {
         int b0 = bytes[0] & 255;
         int b1 = bytes[1] & 255;
         Charset charset;
         if (b0 == 255 && b1 == 254) {
            if (bytes.length >= 4 && bytes[2] == 0 && bytes[3] == 0) {
               return bytes;
            }

            charset = StandardCharsets.UTF_16LE;
         } else {
            if (b0 != 254 || b1 != 255) {
               return bytes;
            }

            charset = StandardCharsets.UTF_16BE;
         }

         try {
            CharBuffer text = charset.newDecoder()
               .onMalformedInput(CodingErrorAction.REPORT)
               .onUnmappableCharacter(CodingErrorAction.REPORT)
               .decode(ByteBuffer.wrap(bytes, 2, bytes.length - 2));
            ByteBuffer utf8 = StandardCharsets.UTF_8
               .newEncoder()
               .onMalformedInput(CodingErrorAction.REPORT)
               .onUnmappableCharacter(CodingErrorAction.REPORT)
               .encode(text);
            return Arrays.copyOfRange(utf8.array(), utf8.arrayOffset() + utf8.position(), utf8.arrayOffset() + utf8.limit());
         } catch (CharacterCodingException e) {
            return bytes;
         }
      } else {
         return bytes;
      }
   }

   static int qaRank(String relativePath, String loweredSessionLog) {
      return SubmitSets.QA_2026.stageOf(relativePath, loweredSessionLog) + 1;
   }

   @FunctionalInterface
   public interface VfsContent {
      byte[] read(Path var1) throws IOException;
   }
}
