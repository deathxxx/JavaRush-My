package com.homework.plugin.service;

import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.task.TaskProfiles;
import com.homework.plugin.util.PluginUnload;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class CourseVcsFiles {
   private static final Object REQUESTOR = CourseVcsFiles.class;
   static final String MARK_KEY = "com.homework.plugin.vcsRootsFix";
   static final String WORKSPACE_FILE = "workspace.xml";

   private CourseVcsFiles() {
   }

   static List<Path> settingsDirs(Path courseRoot) throws IOException {
      Path idea = courseRoot.resolve(".idea");
      if (!Files.isDirectory(idea)) {
         return List.of();
      }

      List<Path> rider = new ArrayList<>();

      try (DirectoryStream<Path> nested = Files.newDirectoryStream(idea, ".idea.*")) {
         for (Path candidate : nested) {
            Path inner = candidate.resolve(".idea");
            if (Files.isDirectory(inner)) {
               rider.add(inner);
            }
         }
      }

      return rider.isEmpty() ? List.of(idea) : rider;
   }

   static CourseVcsSettings.Fix fixFor(Path vcsXml, CourseVcsSettings.Step step) throws IOException {
      String current = Files.isRegularFile(vcsXml) ? Files.readString(vcsXml, StandardCharsets.UTF_8) : null;
      return CourseVcsSettings.fix(
         current, CourseVcsSettings.taskRootsOf(vcsXml.toString(), System.getProperty("user.home"), CourseVcsFiles::keepsTaskGitRoot), step
      );
   }

   static boolean keepsTaskGitRoot(String courseRoot, String folder) {
      return TaskGitRoots.keepsRoot(courseRoot, folder, TaskProfileRows.TABLE, TaskProfiles.Switches.read(), x$0 -> Files.exists(x$0));
   }

   public static void fixBeforeOpen(Path courseRoot, Logger log) {
      fixClosed(courseRoot, log, false);
   }

   public static void repairClosed(Path courseRoot, Logger log) {
      fixClosed(courseRoot, log, true);
   }

   static void fixClosed(Path courseRoot, Logger log, boolean repair) {
      try {
         for (Path dir : settingsDirs(courseRoot)) {
            CourseVcsSettings.Step step = repair ? CourseVcsSettings.Step.FULL : CourseVcsSettings.stepBeforeOpen(Files.exists(dir.resolve("workspace.xml")));
            if (step != CourseVcsSettings.Step.NONE) {
               Path file = dir.resolve("vcs.xml");
               CourseVcsSettings.Fix fix = fixFor(file, step);
               if (fix != null && fix.changed()) {
                  Files.writeString(file, fix.text(), StandardCharsets.UTF_8);
                  log.log(Level.INFO, describe(file, fix));
               }
            }
         }
      } catch (IOException | RuntimeException | LinkageError e) {
         notFixed(log, e);
      }
   }

   public static void fixOpenProject(Project project, Logger log) {
      String basePath = project.getBasePath();
      String root = basePath == null ? null : CourseVcsSettings.courseRootOf(basePath);
      if (root != null) {
         try {
            PropertiesComponent memory = PropertiesComponent.getInstance(project);
            CourseVcsSettings.Step step = CourseVcsSettings.stepFor(memory.getValue("com.homework.plugin.vcsRootsFix"));
            Runnable stepDone = () -> memory.setValue("com.homework.plugin.vcsRootsFix", CourseVcsSettings.markAfter(step));
            checkOpenProject(
               Path.of(root),
               step,
               stepDone,
               (dir, file) -> {
                  VirtualFile folder = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(dir);
                  if (folder != null) {
                     ApplicationManager.getApplication()
                        .invokeLater(() -> writeThroughVfs(folder, file, step, stepDone, log), PluginUnload.or(project.getDisposed()));
                  }
               }
            );
         } catch (IOException | RuntimeException | LinkageError e) {
            notFixed(log, e);
         }
      }
   }

   static void checkOpenProject(Path courseRoot, CourseVcsSettings.Step step, Runnable stepDone, BiConsumer<Path, Path> scheduleWrite) throws IOException {
      if (step != CourseVcsSettings.Step.NONE) {
         for (Path dir : settingsDirs(courseRoot)) {
            Path file = dir.resolve("vcs.xml");
            switch (CourseVcsSettings.outcome(fixFor(file, step))) {
               case RETRY:
               default:
                  break;
               case DONE:
                  stepDone.run();
                  break;
               case WRITE:
                  scheduleWrite.accept(dir, file);
            }
         }
      }
   }

   static void writeStep(Path file, CourseVcsSettings.Step step, CourseVcsFiles.FixWriter writer, Runnable stepDone) throws IOException {
      CourseVcsSettings.Fix fix = fixFor(file, step);
      switch (CourseVcsSettings.outcome(fix)) {
         case RETRY:
         default:
            break;
         case DONE:
            stepDone.run();
            break;
         case WRITE:
            writer.write(fix);
            stepDone.run();
      }
   }

   static void notFixed(Logger log, Throwable failure) {
      if (failure instanceof ProcessCanceledException cancelled) {
         throw cancelled;
      } else {
         log.log(Level.WARNING, "Course project VCS settings not fixed: " + failure, failure);
      }
   }

   private static void writeThroughVfs(VirtualFile folder, Path file, CourseVcsSettings.Step step, Runnable stepDone, Logger log) {
      try {
         WriteAction.run(() -> {
            if (folder.isValid()) {
               writeStep(file, step, fix -> {
                  VirtualFile target = folder.findChild("vcs.xml");
                  if (target == null) {
                     target = folder.createChildData(REQUESTOR, "vcs.xml");
                  }

                  target.setBinaryContent(fix.text().getBytes(StandardCharsets.UTF_8), -1L, -1L, REQUESTOR);
                  log.log(Level.INFO, describe(file, fix));
               }, stepDone);
            }
         });
      } catch (IOException e) {
         log.log(Level.WARNING, "Course project VCS settings not written: " + e);
      }
   }

   private static String describe(Path file, CourseVcsSettings.Fix fix) {
      return "Course project VCS settings fixed: "
         + file
         + (fix.detectionTurnedOff() ? ", root detection turned off" : "")
         + (fix.rootsRemoved() > 0 ? ", task roots removed: " + fix.rootsRemoved() : "");
   }

   @FunctionalInterface
   interface FixWriter {
      void write(CourseVcsSettings.Fix var1) throws IOException;
   }
}
