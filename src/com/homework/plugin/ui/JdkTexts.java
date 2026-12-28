package com.homework.plugin.ui;

import java.util.List;

public final class JdkTexts {
   public static final String NATIVE_TITLE = "jdk.native.offer.title";
   public static final String NATIVE = "jdk.native.offer";
   public static final String NATIVE_INSTALL = "jdk.native.offer.install";
   public static final String NATIVE_LATER = "jdk.native.offer.later";
   public static final String NATIVE_MUTE = "jdk.native.offer.mute";
   public static final String NATIVE_FAILED_TITLE = "jdk.native.failed.title";
   public static final String NATIVE_FAILED = "jdk.native.failed";
   public static final String GAME_ENGINE_DOWNLOAD = "game.engine.download";
   public static final String COURSE_NEEDS_JDK = "jdk.setup.needed";
   public static final String COURSE_WITHOUT_JDK = "jdk.setup.not.for.course";
   public static final List<String> ALL = List.of(
      "jdk.native.offer.title",
      "jdk.native.offer",
      "jdk.native.offer.install",
      "jdk.native.offer.later",
      "jdk.native.offer.mute",
      "jdk.native.failed.title",
      "jdk.native.failed",
      "game.engine.download",
      "jdk.setup.needed",
      "jdk.setup.not.for.course"
   );

   private JdkTexts() {
   }
}
