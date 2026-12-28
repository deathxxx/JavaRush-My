package com.homework.plugin.toolwindow.filestree.popup;

import com.homework.plugin.task.Java2026Gradle;
import java.util.concurrent.TimeUnit;

public final class GradleScripts {
   public static final String LINK_TEXT_KEY = "file.gradle.link";
   public static final long LINKING_HIDES_ITEM_MILLIS = TimeUnit.MINUTES.toMillis(2L);

   private GradleScripts() {
   }

   public static boolean isGradleScript(String fileName) {
      return Java2026Gradle.isGradleRootFile(fileName);
   }

   public static boolean linkingHidesItem(long linkingAgeMillis) {
      return linkingAgeMillis >= 0L && linkingAgeMillis < LINKING_HIDES_ITEM_MILLIS;
   }

   public static boolean showLinkItem(String fileName, boolean gradleSupport, boolean actionPresent, boolean alreadyLinked, boolean linkingJustStarted) {
      return isGradleScript(fileName) && gradleSupport && actionPresent && !alreadyLinked && !linkingJustStarted;
   }
}
