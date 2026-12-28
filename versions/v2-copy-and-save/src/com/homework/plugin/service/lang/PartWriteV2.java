package com.homework.plugin.service.lang;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class PartWriteV2 {
   private PartWriteV2() {
   }

   public static List<Path> linkTargets(V2Layout.Plan plan) {
      return plan.planned().stream().filter(V2Layout.Planned::link).map(V2Layout.Planned::target).toList();
   }

   public static List<PartFolderWrite.Incoming> overwritten(V2Layout.Plan plan, Logger log) {
      Map<V2Layout.Reason, List<String>> scratch = new EnumMap<>(V2Layout.Reason.class);
      if (!plan.named().getOrDefault(V2Layout.Reason.BAD_RECORD, List.of()).isEmpty()) {
         return List.of();
      }

      List<PartFolderWrite.Incoming> files = new ArrayList<>();

      for (V2Layout.Planned one : plan.planned()) {
         if (!one.link()) {
            byte[] bytes = V2Layout.bytes(one, scratch, log);
            if (bytes != null) {
               files.add(new PartFolderWrite.Incoming(one.target(), bytes, one.resource()));
            }
         }
      }

      boolean damaged = !scratch.getOrDefault(V2Layout.Reason.BAD_SUM, List.of()).isEmpty()
         || !scratch.getOrDefault(V2Layout.Reason.BAD_RECORD, List.of()).isEmpty();
      return damaged ? List.of() : files;
   }

   public static List<LinkDownload.Link> linksToWrite(V2Layout.Plan plan) {
      List<LinkDownload.Link> links = new ArrayList<>();

      for (V2Layout.Planned one : plan.planned()) {
         if (one.link()) {
            Path target = one.target();
            if (Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) {
               links.add(one.asLink(false));
            } else if (!LinkDownload.sameSum(target, one.file().size, one.file().sha256)) {
               links.add(one.asLink(true));
            }
         }
      }

      return List.copyOf(links);
   }

   public static PartWriteV2.Outcome writeMissing(V2Layout.Plan plan, Long savedAtMillis, long nowMillis, Consumer<Path> afterWrite, Logger log) {
      return writeMissing(plan, savedAtMillis, nowMillis, afterWrite, PartWriteV2.Replacer.FILES, log);
   }

   static PartWriteV2.Outcome writeMissing(
      V2Layout.Plan plan, Long savedAtMillis, long nowMillis, Consumer<Path> afterWrite, PartWriteV2.Replacer replacer, Logger log
   ) {
      if (plan.leaves()) {
         return PartWriteV2.Outcome.refused(plan.refused(log));
      }

      Map<V2Layout.Reason, List<String>> named = plan.named();
      List<Path> written = new ArrayList<>();
      List<Path> differing = new ArrayList<>();
      List<Path> stale = new ArrayList<>();
      List<Path> resources = new ArrayList<>();
      List<PartFolderWrite.Incoming> offer = new ArrayList<>();
      List<PartFolderWrite.Incoming> held = new ArrayList<>();
      IOException failure = null;

      try {
         Files.createDirectories(plan.root());
      } catch (IOException | RuntimeException e) {
         log.log(Level.INFO, "v2 part: the task folder " + plan.root() + " was not created: " + e);
      }

      sweepFolders(plan, nowMillis, log);

      for (V2Layout.Planned one : plan.planned()) {
         if (one.resource()) {
            resources.add(one.target());
         }

         if (!one.link()) {
            byte[] bytes = V2Layout.bytes(one, named, log);
            if (bytes != null) {
               Path target = one.target();

               try {
                  if (Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) {
                     Files.createDirectories(target.getParent());

                     try {
                        V2Layout.writeNew(target, bytes, V2Layout.Opener.CREATE_NEW);
                     } catch (FileAlreadyExistsException raced) {
                        log.log(Level.INFO, "v2 file " + target + " appeared while writing the part, left as it is");
                        continue;
                     }

                     done(target, written, afterWrite, log);
                  } else {
                     if (!Files.isRegularFile(target)) {
                        throw new IOException(target + " is not a regular file, or cannot tell whether it exists");
                     }

                     if (one.resource()) {
                        if (!LinkDownload.sameSum(target, one.file().size, one.file().sha256)) {
                           replace(one, bytes, written, named, held, afterWrite, replacer, log);
                        }
                     } else {
                        offer.add(new PartFolderWrite.Incoming(target, bytes, false));
                        if (!V2Layout.sameBytes(target, bytes)) {
                           differing.add(target);
                           if (savedAtMillis != null && Files.getLastModifiedTime(target).toMillis() < savedAtMillis) {
                              stale.add(target);
                           }
                        }
                     }
                  }
               } catch (IOException | RuntimeException e) {
                  log.log(Level.INFO, "v2 file " + target + " was not written: " + e);
                  if (failure == null) {
                     failure = e instanceof IOException io ? io : new IOException(e);
                  }
               }
            }
         }
      }

      return new PartWriteV2.Outcome(
         true,
         List.copyOf(written),
         List.copyOf(differing),
         List.copyOf(stale),
         V2Layout.frozen(named),
         linksToWrite(plan),
         linkTargets(plan),
         List.copyOf(resources),
         List.copyOf(offer),
         List.copyOf(held),
         failure
      );
   }

   public static PartWriteV2.Outcome writeHard(V2Layout.Plan plan, Map<Path, Path> staged, long nowMillis, Consumer<Path> afterWrite, Logger log) {
      return writeHard(plan, staged, nowMillis, afterWrite, PartWriteV2.Replacer.FILES, log);
   }

   static PartWriteV2.Outcome writeHard(
      V2Layout.Plan plan, Map<Path, Path> staged, long nowMillis, Consumer<Path> afterWrite, PartWriteV2.Replacer replacer, Logger log
   ) {
      if (plan.leaves()) {
         return PartWriteV2.Outcome.refused(plan.refused(log));
      }

      Map<V2Layout.Reason, List<String>> named = plan.named();
      List<Path> resources = new ArrayList<>();

      for (V2Layout.Planned one : plan.planned()) {
         if (one.resource()) {
            resources.add(one.target());
         }
      }

      Map<V2Layout.Planned, byte[]> decoded = new HashMap<>();

      for (V2Layout.Planned one : plan.planned()) {
         if (!one.link()) {
            byte[] bytes = V2Layout.bytes(one, named, log);
            if (bytes != null) {
               decoded.put(one, bytes);
            }
         }
      }

      if (named.getOrDefault(V2Layout.Reason.BAD_SUM, List.of()).isEmpty() && named.getOrDefault(V2Layout.Reason.BAD_RECORD, List.of()).isEmpty()) {
         List<Path> written = new ArrayList<>();
         List<PartFolderWrite.Incoming> held = new ArrayList<>();
         IOException failure = null;

         try {
            Files.createDirectories(plan.root());
         } catch (IOException | RuntimeException e) {
            log.log(Level.INFO, "v2 part: the task folder " + plan.root() + " was not created: " + e);
         }

         sweepFolders(plan, nowMillis, log);

         for (V2Layout.Planned one : plan.planned()) {
            Path target = one.target();

            try {
               if (one.link()) {
                  if (!Files.exists(target) || !LinkDownload.sameSum(target, one.file().size, one.file().sha256)) {
                     Path part = staged.get(target);
                     if (part == null) {
                        V2Layout.add(named, V2Layout.Reason.LINK, one.shown());
                     } else {
                        try {
                           replacer.withFile(target, part);
                        } catch (ReplaceFile.Busy busy) {
                           log.log(Level.INFO, "v2 link file " + target + " is held by another program, left as it is: " + busy.getCause());
                           V2Layout.add(named, V2Layout.Reason.LINK, one.shown());
                           continue;
                        }

                        done(target, written, afterWrite, log);
                     }
                  }
               } else {
                  byte[] bytes = decoded.get(one);
                  if (bytes != null) {
                     boolean same = one.resource()
                        ? Files.exists(target) && LinkDownload.sameSum(target, one.file().size, one.file().sha256)
                        : V2Layout.sameBytes(target, bytes);
                     if (!same) {
                        replace(one, bytes, written, named, held, afterWrite, replacer, log);
                     }
                  }
               }
            } catch (IOException | RuntimeException e) {
               log.log(Level.INFO, "v2 file " + target + " was not written: " + e);
               if (failure == null) {
                  failure = e instanceof IOException io ? io : new IOException(e);
               }
            }
         }

         return new PartWriteV2.Outcome(
            true,
            List.copyOf(written),
            List.of(),
            List.of(),
            V2Layout.frozen(named),
            List.of(),
            linkTargets(plan),
            List.copyOf(resources),
            List.of(),
            List.copyOf(held),
            failure
         );
      } else {
         log.log(Level.INFO, "v2 part: damaged records, the folder is not overridden");
         return new PartWriteV2.Outcome(
            false, List.of(), List.of(), List.of(), V2Layout.frozen(named), List.of(), linkTargets(plan), List.copyOf(resources), List.of(), List.of(), null
         );
      }
   }

   private static void replace(
      V2Layout.Planned one,
      byte[] bytes,
      List<Path> written,
      Map<V2Layout.Reason, List<String>> named,
      List<PartFolderWrite.Incoming> held,
      Consumer<Path> afterWrite,
      PartWriteV2.Replacer replacer,
      Logger log
   ) throws IOException {
      try {
         replacer.withBytes(one.target(), bytes);
      } catch (ReplaceFile.Busy busy) {
         log.log(Level.INFO, "v2 file " + one.target() + " is held by another program, left as it is: " + busy.getCause());
         V2Layout.add(named, V2Layout.Reason.BUSY, one.shown());
         held.add(new PartFolderWrite.Incoming(one.target(), bytes, one.resource()));
         return;
      }

      done(one.target(), written, afterWrite, log);
   }

   private static void done(Path target, List<Path> written, Consumer<Path> afterWrite, Logger log) {
      written.add(target);

      try {
         afterWrite.accept(target);
      } catch (RuntimeException e) {
         log.log(Level.INFO, "v2 file " + target + " is written; after-write step failed: " + e);
      }
   }

   private static void sweepFolders(V2Layout.Plan plan, long nowMillis, Logger log) {
      Set<Path> folders = new LinkedHashSet<>();

      for (V2Layout.Planned one : plan.planned()) {
         folders.add(one.target().getParent());
      }

      for (Path folder : folders) {
         ReplaceFile.sweep(folder, nowMillis, log);
      }
   }

   public record Outcome(
      boolean laidOut,
      List<Path> written,
      List<Path> differing,
      List<Path> stale,
      Map<V2Layout.Reason, List<String>> named,
      List<LinkDownload.Link> links,
      List<Path> linkTargets,
      List<Path> resources,
      List<PartFolderWrite.Incoming> offer,
      List<PartFolderWrite.Incoming> held,
      IOException failure
   ) {
      public boolean complete() {
         return this.laidOut && this.failure == null && this.named(V2Layout.Reason.BAD_SUM).isEmpty() && this.named(V2Layout.Reason.BAD_RECORD).isEmpty();
      }

      public boolean overridden() {
         return this.laidOut && this.failure == null;
      }

      public List<String> named(V2Layout.Reason reason) {
         return this.named.getOrDefault(reason, List.of());
      }

      public List<String> busy() {
         return this.named(V2Layout.Reason.BUSY);
      }

      public V2Layout.Outcome asLayout() {
         return new V2Layout.Outcome(this.laidOut, this.written, this.named, 0, this.links, this.resources);
      }

      public String describe() {
         StringBuilder line = new StringBuilder(this.asLayout().describe());
         line.append(", ").append(this.differing.size()).append(" differ, ").append(this.stale.size()).append(" older than the server save");
         if (this.failure != null) {
            line.append("; write failed: ").append(this.failure);
         }

         return line.toString();
      }

      static PartWriteV2.Outcome refused(V2Layout.Outcome refused) {
         return new PartWriteV2.Outcome(false, List.of(), List.of(), List.of(), refused.named(), List.of(), List.of(), List.of(), List.of(), List.of(), null);
      }
   }

   interface Replacer {
      PartWriteV2.Replacer FILES = new PartWriteV2.Replacer() {
         @Override
         public void withBytes(Path target, byte[] bytes) throws IOException {
            ReplaceFile.withBytes(target, bytes);
         }

         @Override
         public void withFile(Path target, Path source) throws IOException {
            ReplaceFile.withFile(target, source);
         }
      };

      void withBytes(Path var1, byte[] var2) throws IOException;

      void withFile(Path var1, Path var2) throws IOException;
   }
}
