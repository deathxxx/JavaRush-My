package com.homework.plugin.ui;

import java.util.List;

public final class PartTexts {
   public static final String STALE_TITLE = "part.stale.title";
   public static final String STALE = "part.stale";
   public static final String STALE_TAKE = "part.stale.take";
   public static final String TAKEN_TITLE = "part.stale.taken.title";
   public static final String TAKEN = "part.stale.taken";
   public static final String TAKE_FAILED = "part.stale.failed";
   public static final String TAKE_FAILED_NOTHING = "part.stale.failed.none";
   public static final String OVERWRITTEN_TITLE = "part.overwritten.title";
   public static final String OVERWRITTEN = "part.overwritten";
   public static final String VALIDATE_SOLVED_TITLE = "part.validate.solved.title";
   public static final String VALIDATE_SOLVED = "part.validate.solved";
   public static final List<String> ONE_ARGUMENT = List.of("part.stale", "part.validate.solved", "part.stale.failed.none");
   public static final List<String> TWO_ARGUMENTS = List.of("part.stale.taken", "part.stale.failed", "part.overwritten");
   public static final List<String> ALL = List.of(
      "part.stale.title",
      "part.stale",
      "part.stale.take",
      "part.stale.taken.title",
      "part.stale.taken",
      "part.stale.failed",
      "part.stale.failed.none",
      "part.overwritten.title",
      "part.overwritten",
      "part.validate.solved.title",
      "part.validate.solved"
   );

   private PartTexts() {
   }
}
