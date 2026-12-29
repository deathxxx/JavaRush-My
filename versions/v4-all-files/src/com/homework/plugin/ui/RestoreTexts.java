package com.homework.plugin.ui;

import java.util.List;

public final class RestoreTexts {
   public static final String QUESTION = "project.restore.choice";
   public static final String REPAIR = "project.restore.repair";
   public static final String REBUILD = "project.restore.rebuild";
   public static final String CANCEL = "project.restore.cancel";
   public static final String REPAIRED = "project.restore.repaired";
   public static final String REPAIRED_COPY = "project.restore.repaired.copy";
   public static final String REPAIR_INCOMPLETE = "project.restore.repair.incomplete";
   public static final String REPAIR_INCOMPLETE_COPY = "project.restore.repair.incomplete.copy";
   public static final String REBUILT = "project.restore.rebuilt";
   public static final String MOVE_FAILED = "project.restore.move.failed";
   public static final String FAILED_COPY = "project.restore.failed.copy";
   public static final String INTERRUPTED = "project.restore.interrupted";
   public static final List<String> ONE_ARGUMENT = List.of(
      "project.restore.repaired.copy",
      "project.restore.repair.incomplete.copy",
      "project.restore.rebuilt",
      "project.restore.move.failed",
      "project.restore.failed.copy",
      "project.restore.interrupted"
   );
   public static final List<String> ALL = List.of(
      "project.restore.choice",
      "project.restore.repair",
      "project.restore.rebuild",
      "project.restore.cancel",
      "project.restore.repaired",
      "project.restore.repaired.copy",
      "project.restore.repair.incomplete",
      "project.restore.repair.incomplete.copy",
      "project.restore.rebuilt",
      "project.restore.move.failed",
      "project.restore.failed.copy",
      "project.restore.interrupted"
   );

   private RestoreTexts() {
   }
}
