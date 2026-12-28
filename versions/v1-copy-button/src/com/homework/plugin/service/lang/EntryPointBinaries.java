package com.homework.plugin.service.lang;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CoderResult;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Stream;

public final class EntryPointBinaries {
   static final int PROBE_BYTES = 8192;
   private static final Map<String, Set<String>> REMEMBERED = new ConcurrentHashMap<>();

   private EntryPointBinaries() {
   }

   public static void remember(String normalizedKey, Set<String> binary) {
      if (normalizedKey != null) {
         if (binary.isEmpty()) {
            REMEMBERED.remove(normalizedKey);
         } else {
            REMEMBERED.put(normalizedKey, Set.copyOf(binary));
         }
      }
   }

   public static <F> List<F> without(String normalizedKey, List<F> candidates, Function<F, String> relativePath) {
      Set<String> binary = normalizedKey == null ? null : REMEMBERED.get(normalizedKey);
      if (binary != null && !binary.isEmpty()) {
         List<F> kept = new ArrayList<>();

         for (F candidate : candidates) {
            String relative = relativePath.apply(candidate);
            if (relative == null || !binary.contains(relative)) {
               kept.add(candidate);
            }
         }

         return kept;
      } else {
         return candidates;
      }
   }

   public static Set<String> scan(String normalizedKey, Path taskRoot) {
      Set<String> binary = new HashSet<>();
      if (taskRoot != null && Files.isDirectory(taskRoot)) {
         TaskFolderWalk.Tree<Path> disk = new TaskFolderWalk.Tree<Path>() {
            public List<Path> children(Path folder) {
               try (Stream<Path> children = Files.list(folder)) {
                  return children.toList();
               } catch (IOException | RuntimeException unreadable) {
                  return List.of();
               }
            }

            public boolean isFolder(Path file) {
               return Files.isDirectory(file, LinkOption.NOFOLLOW_LINKS);
            }

            public String name(Path file) {
               return file.getFileName().toString();
            }
         };

         for (Path file : TaskFolderWalk.collect(
            taskRoot,
            disk,
            TaskFolderWalk.entrySkip(normalizedKey, SolutionFileFilter.profileFor(normalizedKey), taskRoot, folder -> false),
            x$0 -> Files.isRegularFile(x$0)
         )) {
            if (isBinary(file)) {
               binary.add(relative(taskRoot, file));
            }
         }

         return binary;
      } else {
         return binary;
      }
   }

   static boolean isBinary(Path file) {
      try (InputStream in = Files.newInputStream(file)) {
         byte[] head = in.readNBytes(8192);
         boolean whole = head.length < 8192 || in.read() < 0;
         return !strictUtf8(head, whole);
      } catch (IOException | RuntimeException unreadable) {
         return false;
      }
   }

   static boolean strictUtf8(byte[] bytes, boolean whole) {
      CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
      ByteBuffer in = ByteBuffer.wrap(bytes);
      CharBuffer out = CharBuffer.allocate(bytes.length + 1);
      CoderResult result = decoder.decode(in, out, whole);
      if (result.isError()) {
         return false;
      }

      if (whole) {
         try {
            return !decoder.flush(out).isError();
         } catch (IllegalStateException unexpected) {
            return false;
         }
      } else {
         return in.remaining() <= 3;
      }
   }

   private static String relative(Path root, Path file) {
      StringBuilder relative = new StringBuilder();

      for (Path name : root.relativize(file)) {
         if (!relative.isEmpty()) {
            relative.append('/');
         }

         relative.append(name);
      }

      return relative.toString();
   }

   static void forget() {
      REMEMBERED.clear();
   }
}
