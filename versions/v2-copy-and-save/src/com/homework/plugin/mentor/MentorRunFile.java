package com.homework.plugin.mentor;

import com.homework.plugin.service.shared.SharedFiles;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class MentorRunFile {
   public static final String OUTPUT = "output.txt";
   private final Path file;
   private final Path folderFile;
   private final Path outputFile;
   private final RunRecord.Run run;
   private final long generation;
   private final Supplier<Instant> clock;
   private final Logger log;
   private boolean finished;
   private boolean progressed;

   MentorRunFile(Path file, RunRecord.Run run, Supplier<Instant> clock, Logger log) {
      this(file, run, 0L, clock, log);
   }

   MentorRunFile(Path file, RunRecord.Run run, long generation, Supplier<Instant> clock, Logger log) {
      this(file, null, run, generation, clock, log);
   }

   MentorRunFile(Path file, Path folderFile, RunRecord.Run run, long generation, Supplier<Instant> clock, Logger log) {
      this(file, folderFile, null, run, generation, clock, log);
   }

   MentorRunFile(Path file, Path folderFile, Path outputFile, RunRecord.Run run, long generation, Supplier<Instant> clock, Logger log) {
      this.file = file;
      this.folderFile = folderFile;
      this.outputFile = outputFile;
      this.run = run;
      this.generation = generation;
      this.clock = clock;
      this.log = log;
   }

   public static MentorRunFile of(String taskKey, String executor, String startedBy, long generation, Logger log) {
      Instant now = Instant.now();
      if (!MentorCheckFile.enabled(System.getProperty("javarush.plugin.mentor-files"))) {
         return new MentorRunFile(null, new RunRecord.Run(taskKey, executor, now, null), generation, Instant::now, log);
      }

      try {
         Path path = MentorCheckFile.fileFor(Path.of(System.getProperty("user.home")), SharedFiles.directoryName(), "run", taskKey);
         CheckRecord.Owner owner = MentorTaskFolder.owner(log);
         return new MentorRunFile(
            path,
            MentorTaskFolder.fileFor(owner, taskKey, "run.json"),
            MentorTaskFolder.fileFor(owner, taskKey, "output.txt"),
            new RunRecord.Run(taskKey, executor, now, MentorCheckFile.plugin(), startedBy, owner),
            generation,
            Instant::now,
            log
         );
      } catch (RuntimeException | LinkageError e) {
         log.log(Level.INFO, "Mentor run file is not written for " + taskKey, e);
         return new MentorRunFile(null, new RunRecord.Run(taskKey, executor, now, null), generation, Instant::now, log);
      }
   }

   public synchronized void started() {
      if (!this.finished && !this.progressed) {
         this.write(() -> RunRecord.running(this.run));
         this.writeOutput("");
      }
   }

   public synchronized void progress(RunRecord.Live live, String console) {
      if (!this.finished) {
         this.progressed = true;
         if (live != null) {
            this.write(() -> RunRecord.running(this.run, live));
         }

         if (console != null) {
            this.writeOutput(console);
         }
      }
   }

   public synchronized void done(int exitCode, OutputCapture.Snapshot stdout, OutputCapture.Snapshot stderr) {
      this.finished = true;
      Instant end = this.clock.get();
      this.write(() -> RunRecord.done(this.run, end, exitCode, stdout, stderr));
   }

   public synchronized void done(int exitCode, RunRecord.Live live, String console) {
      this.finished = true;
      Instant end = this.clock.get();
      this.write(() -> RunRecord.done(this.run, end, exitCode, live));
      this.writeOutput(console);
   }

   public synchronized void notStarted(String reason, List<RunRecord.CompileError> compilation) {
      this.notStarted(reason, compilation, null);
   }

   public synchronized void notStarted(String reason, List<RunRecord.CompileError> compilation, String message) {
      this.finished = true;
      Instant end = this.clock.get();
      this.write(() -> RunRecord.notStarted(this.run, end, reason, compilation, message));
      this.writeOutput("");
   }

   private void write(Supplier<String> json) {
      if (this.file != null && (this.generation == 0L || MentorRunWatch.isLatest(this.run.taskKey(), this.generation))) {
         MentorTaskFolder.writeBoth(this.file, this.folderFile, json, this.log);
      }
   }

   private void writeOutput(String console) {
      if (this.file != null
         && this.outputFile != null
         && console != null
         && (this.generation == 0L || MentorRunWatch.isLatest(this.run.taskKey(), this.generation))) {
         MentorTaskFolder.writeBoth(null, this.outputFile, () -> console, this.log);
      }
   }
}
