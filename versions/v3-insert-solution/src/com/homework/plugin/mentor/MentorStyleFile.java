package com.homework.plugin.mentor;

import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.shared.SharedFiles;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class MentorStyleFile {
   public static final MentorStyleFile NONE = new MentorStyleFile(null, null, null, Instant::now, null);
   private static final Map<String, Long> LATEST = new ConcurrentHashMap<>();
   private static final AtomicLong RUNS = new AtomicLong();
   private final Path file;
   private final Path folderFile;
   private final long run;
   private final StyleRecord.Style style;
   private final String root;
   private final Supplier<Instant> clock;
   private final Logger log;
   private boolean finished;

   MentorStyleFile(Path file, StyleRecord.Style style, String root, Supplier<Instant> clock, Logger log) {
      this(file, style, root, 0L, clock, log);
   }

   MentorStyleFile(Path file, StyleRecord.Style style, String root, long run, Supplier<Instant> clock, Logger log) {
      this(file, null, style, root, run, clock, log);
   }

   MentorStyleFile(Path file, Path folderFile, StyleRecord.Style style, String root, long run, Supplier<Instant> clock, Logger log) {
      this.file = file;
      this.folderFile = folderFile;
      this.run = run;
      this.style = style;
      this.root = root;
      this.clock = clock;
      this.log = log;
   }

   public static MentorStyleFile forCurrentProject(String taskKey, Logger log) {
      String root = null;

      try {
         Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
         root = project == null ? null : project.getBasePath();
      } catch (RuntimeException | LinkageError e) {
         log.log(Level.INFO, "Mentor style file: no project root for " + taskKey, e);
      }

      return of(taskKey, root, log);
   }

   public static MentorStyleFile of(String taskKey, String root, Logger log) {
      if (taskKey != null && MentorCheckFile.enabled(System.getProperty("javarush.plugin.mentor-files"))) {
         try {
            Path path = MentorCheckFile.fileFor(Path.of(System.getProperty("user.home")), SharedFiles.directoryName(), "style", taskKey);
            CheckRecord.Owner owner = MentorTaskFolder.owner(log);
            return new MentorStyleFile(
               path,
               MentorTaskFolder.fileFor(owner, taskKey, "style.json"),
               new StyleRecord.Style(taskKey, Instant.now(), MentorCheckFile.plugin(), owner),
               root,
               begin(taskKey),
               Instant::now,
               log
            );
         } catch (RuntimeException | LinkageError e) {
            log.log(Level.INFO, "Mentor style file is not written for " + taskKey, e);
            return NONE;
         }
      } else {
         return NONE;
      }
   }

   public synchronized void started() {
      if (!this.finished) {
         this.write(() -> StyleRecord.running(this.style));
      }
   }

   static long begin(String taskKey) {
      long number = RUNS.incrementAndGet();
      LATEST.put(taskKey, number);
      return number;
   }

   static boolean isLatest(String taskKey, long run) {
      Long latest = LATEST.get(taskKey);
      return latest != null && latest == run;
   }

   public synchronized void done(List<AuditEvent> errors, List<AuditEvent> exceptions, int files) {
      if (!this.finished) {
         this.finished = true;
         Instant end = this.clock.get();
         this.write(() -> StyleRecord.done(this.style, end, issues(errors, this.root), parseFailed(errors, exceptions), files));
      }
   }

   public synchronized void notStarted() {
      if (!this.finished) {
         this.finished = true;
         Instant end = this.clock.get();
         this.write(() -> StyleRecord.notStarted(this.style, end));
      }
   }

   static List<StyleRecord.Issue> issues(List<AuditEvent> events, String root) {
      List<StyleRecord.Issue> issues = new ArrayList<>();

      for (AuditEvent event : events) {
         issues.add(
            new StyleRecord.Issue(
               MentorApi.relative(root, event.getFileName()),
               event.getLine(),
               event.getColumn(),
               StyleRecord.severity(event.getSeverityLevel() == null ? null : event.getSeverityLevel().getName()),
               event.getMessage(),
               StyleRecord.rule(event.getModuleId(), event.getSourceName())
            )
         );
      }

      return issues;
   }

   static boolean parseFailed(List<AuditEvent> errors, List<AuditEvent> exceptions) {
      if (!exceptions.isEmpty()) {
         return true;
      }

      for (AuditEvent event : errors) {
         if (event.getViolation() != null && "general.exception".equals(event.getViolation().getKey())) {
            return true;
         }
      }

      return false;
   }

   private void write(Supplier<String> json) {
      if (this.file != null && (this.run == 0L || isLatest(this.style.taskKey(), this.run))) {
         MentorTaskFolder.writeBoth(this.file, this.folderFile, json, this.log);
      }
   }
}
