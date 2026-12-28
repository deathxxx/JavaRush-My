package com.homework.plugin.service.lang;

import com.homework.plugin.client.TaskFileV2Check;
import com.homework.plugin.client.dto.v2.TaskFileV2;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class V2Layout {
   private V2Layout() {
   }

   public static V2Layout.Outcome layOut(
      TaskFileV2[] files, Path srcRoot, Path taskRoot, Function<String, String> placement, boolean windows, Consumer<Path> afterWrite, Logger log
   ) {
      V2Layout.Plan plan = plan(files, srcRoot, taskRoot, placement, windows, log);
      if (plan.leaves()) {
         return plan.refused(log);
      }

      Path root = plan.root();
      Map<V2Layout.Reason, List<String>> named = plan.named();

      try {
         Files.createDirectories(root);
      } catch (IOException | RuntimeException e) {
         log.log(Level.INFO, "v2 layout: the task folder " + root + " was not created: " + e);
      }

      List<Path> written = new ArrayList<>();
      List<LinkDownload.Link> links = new ArrayList<>();
      List<Path> resources = new ArrayList<>();
      int outsideTaskFolder = 0;

      for (V2Layout.Planned plan1 : plan.planned()) {
         TaskFileV2 file = plan1.file();
         if (plan1.resource()) {
            resources.add(plan1.target());
         }

         if (plan1.link()) {
            links.add(plan1.asLink(false));
         } else {
            byte[] bytes = bytes(plan1, named, log);
            if (bytes != null) {
               Path target = plan1.target();

               try {
                  Files.createDirectories(target.getParent());
                  writeNew(target, bytes, V2Layout.Opener.CREATE_NEW);
               } catch (FileAlreadyExistsException exists) {
                  if (sameBytes(target, bytes)) {
                     log.log(Level.INFO, "v2 file " + target + " is already there with the same bytes");
                     continue;
                  }

                  log.log(Level.INFO, "v2 file " + target + " already exists with other content, left as it is");
                  add(named, V2Layout.Reason.NOT_WRITTEN, plan1.shown());
                  continue;
               } catch (IOException | RuntimeException failed) {
                  log.log(Level.INFO, "v2 file " + target + " was not written: " + failed);
                  add(named, V2Layout.Reason.NOT_WRITTEN, plan1.shown());
                  continue;
               }

               written.add(target);
               if (!target.startsWith(root)) {
                  outsideTaskFolder++;
                  log.log(Level.INFO, "v2 file " + file.path + " is laid out outside the task folder, where v1 puts it: " + target);
               }

               try {
                  afterWrite.accept(target);
               } catch (RuntimeException e) {
                  log.log(Level.INFO, "v2 file " + target + " is written; after-write step failed: " + e);
               }
            }
         }
      }

      return new V2Layout.Outcome(true, List.copyOf(written), frozen(named), outsideTaskFolder, List.copyOf(links), List.copyOf(resources));
   }

   public static V2Layout.Plan plan(TaskFileV2[] files, Path srcRoot, Path taskRoot, Function<String, String> placement, boolean windows, Logger log) {
      Map<V2Layout.Reason, List<String>> named = new EnumMap<>(V2Layout.Reason.class);
      List<String> outside = new ArrayList<>();
      Path root = taskRoot.toAbsolutePath().normalize();

      for (TaskFileV2 file : files) {
         if (file != null && TaskPathRule.leavesFolder(file.path)) {
            outside.add(file.path);
         }
      }

      if (!outside.isEmpty()) {
         return new V2Layout.Plan(List.of(), named, List.copyOf(outside), "the raw path", root);
      }

      Path src = srcRoot.toAbsolutePath().normalize();
      List<V2Layout.Planned> planned = new ArrayList<>();

      for (int i = 0; i < files.length; i++) {
         TaskFileV2 file = files[i];
         if (file != null && TaskFileV2Check.problem(file) == null) {
            Path target;
            try {
               String relative = placement.apply(file.path);
               target = src.resolve(relative).normalize();
            } catch (InvalidPathException badName) {
               log.log(Level.INFO, "v2 file " + file.path + ": the name is not valid on this system: " + badName.getMessage());
               add(named, V2Layout.Reason.BAD_NAME, shownRaw(src, root, file.path));
               continue;
            } catch (RuntimeException placementFailed) {
               log.log(Level.INFO, "v2 file " + file.path + ": no place for it: " + placementFailed);
               add(named, V2Layout.Reason.NOT_WRITTEN, shownRaw(src, root, file.path));
               continue;
            }

            if (target.startsWith(src) && !target.equals(src)) {
               String shown = shown(root, target, file.path);
               if (hasNameSystemRefuses(src.relativize(target), windows)) {
                  log.log(Level.INFO, "v2 file " + file.path + ": the name is not valid on this system, skipped");
                  add(named, V2Layout.Reason.BAD_NAME, shown);
               } else {
                  planned.add(new V2Layout.Planned(file, target, shown));
               }
            } else {
               outside.add(file.path);
            }
         } else {
            String shown = file != null && file.path != null && !file.path.isEmpty() ? shownRaw(src, root, file.path) : "#" + (i + 1);
            log.log(Level.INFO, "v2 record " + shown + " is not valid (" + (file == null ? "null" : TaskFileV2Check.problem(file)) + "), not written");
            add(named, V2Layout.Reason.BAD_RECORD, shown);
         }
      }

      return new V2Layout.Plan(List.copyOf(planned), named, List.copyOf(outside), "the module layout", root);
   }

   public static byte[] bytes(V2Layout.Planned plan, Map<V2Layout.Reason, List<String>> named, Logger log) {
      TaskFileV2 file = plan.file();

      byte[] bytes;
      try {
         bytes = TaskFileBytes.decodeV2(file.content);
      } catch (IllegalArgumentException notBase64) {
         log.log(Level.INFO, "v2 file " + file.path + ": content is not base64: " + notBase64.getMessage());
         add(named, V2Layout.Reason.BAD_RECORD, plan.shown());
         return null;
      }

      if (!TaskFileBytes.matches(bytes, file.size, file.sha256)) {
         log.log(
            Level.INFO, "v2 file " + file.path + ": " + bytes.length + " bytes do not match size " + file.size + " and sha256 " + file.sha256 + ", not written"
         );
         add(named, V2Layout.Reason.BAD_SUM, plan.shown());
         return null;
      } else {
         return bytes;
      }
   }

   static Map<V2Layout.Reason, List<String>> frozen(Map<V2Layout.Reason, List<String>> named) {
      Map<V2Layout.Reason, List<String>> copy = new EnumMap<>(V2Layout.Reason.class);
      named.forEach((reason, names) -> copy.put(reason, List.copyOf((Collection<? extends String>)names)));
      return Collections.unmodifiableMap(copy);
   }

   private static boolean hasNameSystemRefuses(Path relative, boolean windows) {
      for (Path name : relative) {
         String segment = name.toString();
         if (TaskPathRule.tooLong(segment, windows) || windows && TaskPathRule.notCreatableOnWindows(segment)) {
            return true;
         }
      }

      return false;
   }

   static boolean sameBytes(Path target, byte[] bytes) {
      try {
         return Files.isRegularFile(target) && Files.size(target) == bytes.length && Arrays.equals(Files.readAllBytes(target), bytes);
      } catch (IOException | RuntimeException unreadable) {
         return false;
      }
   }

   private static String shownRaw(Path src, Path root, String raw) {
      try {
         return shown(root, src.resolve(raw).normalize(), raw);
      } catch (InvalidPathException badName) {
         return raw;
      }
   }

   private static String shown(Path root, Path target, String raw) {
      if (target.startsWith(root) && !target.equals(root)) {
         StringBuilder shown = new StringBuilder();

         for (Path name : root.relativize(target)) {
            if (!shown.isEmpty()) {
               shown.append('/');
            }

            shown.append(name);
         }

         return shown.toString();
      } else {
         return raw;
      }
   }

   static void writeNew(Path target, byte[] bytes, V2Layout.Opener opener) throws IOException {
      OutputStream out = opener.open(target);

      try {
         try (out) {
            out.write(bytes);
         }
      } catch (IOException | RuntimeException failed) {
         try {
            Files.deleteIfExists(target);
         } catch (IOException var7) {
         }

         throw failed;
      }
   }

   private static V2Layout.Outcome notLaidOut(List<String> outside, String judged, Logger log) {
      log.log(Level.INFO, "v2 layout: nothing laid out, " + judged + " leaves the task folder: " + outside);
      return new V2Layout.Outcome(false, List.of(), Map.of(V2Layout.Reason.OUTSIDE, List.copyOf(outside)), 0);
   }

   static void add(Map<V2Layout.Reason, List<String>> named, V2Layout.Reason reason, String shown) {
      named.computeIfAbsent(reason, r -> new ArrayList<>()).add(shown);
   }

   @FunctionalInterface
   interface Opener {
      V2Layout.Opener CREATE_NEW = target -> Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);

      OutputStream open(Path var1) throws IOException;
   }

   public record Outcome(
      boolean laidOut, List<Path> written, Map<V2Layout.Reason, List<String>> named, int outsideTaskFolder, List<LinkDownload.Link> links, List<Path> resources
   ) {
      public Outcome(boolean laidOut, List<Path> written, Map<V2Layout.Reason, List<String>> named, int outsideTaskFolder, List<LinkDownload.Link> links) {
         this(laidOut, written, named, outsideTaskFolder, links, List.of());
      }

      public Outcome(boolean laidOut, List<Path> written, Map<V2Layout.Reason, List<String>> named, int outsideTaskFolder) {
         this(laidOut, written, named, outsideTaskFolder, List.of());
      }

      public List<String> named(V2Layout.Reason reason) {
         return this.named.getOrDefault(reason, List.of());
      }

      public String describe() {
         StringBuilder line = new StringBuilder(this.laidOut ? "laid out" : "NOT laid out").append(", ").append(this.written.size()).append(" written");
         if (this.outsideTaskFolder > 0) {
            line.append(" (").append(this.outsideTaskFolder).append(" outside the task folder)");
         }

         this.named.forEach((reason, names) -> line.append(", ").append(reason).append(": ").append(names.size()));
         if (!this.links.isEmpty()) {
            line.append(", ").append(this.links.size()).append(" link(s) to fetch");
         }

         return line.toString();
      }
   }

   public record Plan(List<V2Layout.Planned> planned, Map<V2Layout.Reason, List<String>> named, List<String> outside, String judged, Path root) {
      public boolean leaves() {
         return !this.outside.isEmpty();
      }

      public V2Layout.Outcome refused(Logger log) {
         return V2Layout.notLaidOut(this.outside, this.judged, log);
      }
   }

   public record Planned(TaskFileV2 file, Path target, String shown) {
      public boolean resource() {
         return TaskFileV2Check.readonly(this.file);
      }

      public boolean link() {
         return this.file.url != null;
      }

      public LinkDownload.Link asLink(boolean replace) {
         return new LinkDownload.Link(this.file.url, this.file.size, this.file.sha256, this.target, this.shown, replace);
      }
   }

   public enum Reason {
      OUTSIDE,
      BAD_NAME,
      BAD_SUM,
      LINK,
      BAD_RECORD,
      NOT_WRITTEN,
      BUSY;
   }
}
