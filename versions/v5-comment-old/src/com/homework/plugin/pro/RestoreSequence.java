package com.homework.plugin.pro;

import com.homework.plugin.service.ProjectBackup;
import com.homework.plugin.service.ProjectTemplate;
import com.homework.plugin.task.RestoreChoice;
import com.homework.plugin.util.Failures;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

final class RestoreSequence {
   static final String SDK_REMOVAL_FAILED = "Restore project structure: the course SDK entries were not removed";
   static final String SDK_KEPT = "Restore project structure: the course has no Java, the course SDK entries are kept";
   static final String MOVE_FAILED = "Restore project structure: the project folder was not moved aside, nothing is changed: ";
   static final String REPAIR_FAILED = "Restore project structure: the project files were not all repaired";
   static final String INTERRUPTED = "Restore project structure interrupted, the previous project folder is kept as ";
   static final String REPAIR_INTERRUPTED = "Restore project structure interrupted while repairing, the project folder is in place";
   static final String REPAIRED_OPEN_INTERRUPTED = "Restore project structure interrupted while opening the repaired project, the project folder is in place";

   private RestoreSequence() {
   }

   static RestoreSequence.Result run(RestoreChoice.Mode mode, RestoreSequence.Steps steps, Logger log) {
      steps.leaveCurrentTask();
      if (!steps.closeAllProjects()) {
         steps.returnToOpenProject();
         log.info("Restore project structure cancelled: the projects were not closed");
         return new RestoreSequence.Result(RestoreSequence.Outcome.CANCELLED, null);
      }

      Path movedTo = null;
      if (mode == RestoreChoice.Mode.REBUILD) {
         ProjectBackup.Moved moved = steps.moveProjectAside();
         if (moved.status() == ProjectBackup.Status.FAILED) {
            log.log(Level.WARNING, "Restore project structure: the project folder was not moved aside, nothing is changed: " + moved.from(), moved.failure());
            steps.openCourseProject();
            return new RestoreSequence.Result(RestoreSequence.Outcome.MOVE_FAILED, moved.from());
         }

         movedTo = moved.to();
         log.info("Restore project structure: the project folder " + (movedTo == null ? "was absent" : "is moved to " + movedTo));
      }

      boolean opening = false;
      Path copy = movedTo;
      RestoreSequence.Outcome done = RestoreSequence.Outcome.RESTORED;

      try {
         removeCourseSdk(steps, log);
         if (mode == RestoreChoice.Mode.REPAIR) {
            ProjectTemplate.Repaired repaired = steps.repairProjectFiles();
            copy = repaired.replaced().isEmpty() ? null : repaired.copy();
            if (repaired.failure() != null) {
               log.log(
                  Level.WARNING,
                  "Restore project structure: the project files were not all repaired; written " + repaired.written().size() + ", copies in " + repaired.copy(),
                  repaired.failure()
               );
               done = RestoreSequence.Outcome.REPAIR_INCOMPLETE;
            } else {
               log.info(
                  "Restore project structure: project files repaired, written "
                     + repaired.written().size()
                     + ", rewritten "
                     + repaired.replaced().size()
                     + (copy == null ? "" : ", copies in " + copy)
               );
               done = RestoreSequence.Outcome.REPAIRED;
            }
         } else if (mode == RestoreChoice.Mode.DELETE) {
            steps.deleteProjectDirectory();
         }

         opening = true;
         steps.openCourseProject();
         return new RestoreSequence.Result(steps.projectDirectoryExists() ? done : RestoreSequence.Outcome.FAILED, copy);
      } catch (RuntimeException | Error escaped) {
         if (movedTo != null || mode == RestoreChoice.Mode.REPAIR) {
            log.log(
               Level.WARNING,
               (
                     movedTo != null
                        ? "Restore project structure interrupted, the previous project folder is kept as " + movedTo
                        : (
                           opening
                              ? "Restore project structure interrupted while opening the repaired project, the project folder is in place"
                              : "Restore project structure interrupted while repairing, the project folder is in place"
                        )
                  )
                  + " ("
                  + escaped
                  + ")"
            );
            if (!opening) {
               try {
                  steps.openCourseProject();
               } catch (RuntimeException | Error next) {
                  escaped.addSuppressed(next);
               }
            }

            try {
               steps.show(
                  movedTo != null ? interrupted(movedTo) : notice(new RestoreSequence.Result(opening ? done : RestoreSequence.Outcome.REPAIR_INCOMPLETE, copy))
               );
            } catch (RuntimeException | Error next) {
               escaped.addSuppressed(next);
            }
         }

         throw escaped;
      }
   }

   private static void removeCourseSdk(RestoreSequence.Steps steps, Logger log) {
      steps.rememberCourseSdk();
      if (!steps.courseNeedsJdk()) {
         log.info("Restore project structure: the course has no Java, the course SDK entries are kept");
      } else {
         try {
            steps.removeCourseSdkEntries();
         } catch (Exception failure) {
            Failures.logUnlessCancelled(log, "Restore project structure: the course SDK entries were not removed", failure);
            steps.reportToIde("Restore project structure: the course SDK entries were not removed", failure);
         }
      }
   }

   static RestoreSequence.Notice notice(RestoreSequence.Result result) {
      Path copy = result.copy();
      String where = copy == null ? null : copy.toString();

      return switch (result.outcome()) {
         case CANCELLED -> null;
         case RESTORED -> where == null
            ? new RestoreSequence.Notice(false, "project.restore.success", null)
            : new RestoreSequence.Notice(false, "project.restore.rebuilt", where);
         case REPAIRED -> where == null
            ? new RestoreSequence.Notice(false, "project.restore.repaired", null)
            : new RestoreSequence.Notice(false, "project.restore.repaired.copy", where);
         case REPAIR_INCOMPLETE -> where == null
            ? new RestoreSequence.Notice(true, "project.restore.repair.incomplete", null)
            : new RestoreSequence.Notice(true, "project.restore.repair.incomplete.copy", where);
         case MOVE_FAILED -> new RestoreSequence.Notice(true, "project.restore.move.failed", where);
         case FAILED -> where == null
            ? new RestoreSequence.Notice(true, "project.restore.failed", null)
            : new RestoreSequence.Notice(true, "project.restore.failed.copy", where);
      };
   }

   static RestoreSequence.Notice interrupted(Path copy) {
      return new RestoreSequence.Notice(true, "project.restore.interrupted", copy.toString());
   }

   record Notice(boolean warning, String key, String argument) {
   }

   enum Outcome {
      CANCELLED,
      RESTORED,
      REPAIRED,
      REPAIR_INCOMPLETE,
      MOVE_FAILED,
      FAILED;
   }

   record Result(RestoreSequence.Outcome outcome, Path copy) {
   }

   interface Steps {
      void leaveCurrentTask();

      boolean closeAllProjects();

      void returnToOpenProject();

      ProjectBackup.Moved moveProjectAside();

      void rememberCourseSdk();

      boolean courseNeedsJdk();

      void removeCourseSdkEntries();

      void reportToIde(String var1, Exception var2);

      ProjectTemplate.Repaired repairProjectFiles();

      void deleteProjectDirectory();

      void openCourseProject();

      boolean projectDirectoryExists();

      void show(RestoreSequence.Notice var1);
   }
}
