package com.homework.plugin.service.lang;

import com.homework.plugin.task.TaskProfileRows;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public final class SolutionFileFilter {
   static final long PYTHON_2026_MAX_OTHER_FILE_BYTES = 102400L;
   static final long JAVA_2026_MAX_OTHER_FILE_BYTES = 102400L;
   static final long SHELL_2026_MAX_OTHER_FILE_BYTES = 102400L;
   static final long QA_2026_MAX_OTHER_FILE_BYTES = 102400L;
   private static final Pattern POLKA_SHOP_NAME = Pattern.compile("\"name\"\\s*:\\s*\"polka-shop\"");
   static final long POLKA_SHOP_MANIFEST_LIMIT = 65536L;
   private static final SubmitSet.Rule LOCK_FILES = SubmitSet.Rule.of(SubmitSets.LOCK_FILES);

   private SolutionFileFilter() {
   }

   public static SolutionFileFilter.Profile profileFor(String normalizedKey) {
      return TaskProfileRows.forKey(normalizedKey).submitSet();
   }

   static SubmitSet setOf(SolutionFileFilter.Profile profile) {
      return profile == null ? SubmitSets.DEFAULT : profile.set();
   }

   public static boolean capsSize(SolutionFileFilter.Profile profile) {
      return setOf(profile).capsSize();
   }

   public static boolean knowsSessionLog(SolutionFileFilter.Profile profile) {
      return setOf(profile).knowsSessionLog();
   }

   public static boolean isSendable(Path taskRoot, Path file) {
      return isSendable(SolutionFileFilter.Profile.DEFAULT, taskRoot, file);
   }

   public static boolean isSendable(SolutionFileFilter.Profile profile, Path taskRoot, Path file) {
      String[] relative = loweredRelative(taskRoot, file);
      return relative != null && setOf(profile).sendable(relative);
   }

   public static boolean fitsSize(SolutionFileFilter.Profile profile, Path taskRoot, Path file, long sizeBytes, String sessionLogDirectory) {
      SubmitSet set = setOf(profile);
      if (set.capsSize() && sizeBytes > set.sizeLimit()) {
         String[] relative = loweredRelative(taskRoot, file);
         return relative == null || set.sendsAtAnySize(relative, sessionLogDirectory);
      } else {
         return true;
      }
   }

   public static boolean skipsDirectory(SolutionFileFilter.Profile profile, String directoryName) {
      return setOf(profile).skipsDirectory(directoryName);
   }

   public static boolean closesDirectory(SolutionFileFilter.Profile profile, String directoryName) {
      return setOf(profile).closesDirectoryNamed(directoryName);
   }

   public static boolean hidesEntryPoint(SolutionFileFilter.Profile profile, String[] lowered, Predicate<SubmitSet.Signature> signature) {
      return lowered != null && lowered.length > 0 && setOf(profile).hidesEntryPoint(lowered, signature);
   }

   public static boolean isPythonServiceDirectory(String directoryName) {
      return SubmitSets.PYTHON_2026.closesDirectoryNamed(directoryName);
   }

   public static boolean skipsDirectory(SolutionFileFilter.Profile profile, Path taskRoot, Path dir) {
      Path name = dir == null ? null : dir.getFileName();
      if (name == null) {
         return false;
      }

      SubmitSet set = setOf(profile);
      if (set.skipsDirectory(name.toString())) {
         return true;
      }

      String[] relative = loweredRelative(taskRoot, dir);
      return relative != null
         && (set.closesByPath(relative, signature -> signature.holds(dir)) || set.skipsPythonEnvironment(relative, () -> isPythonEnvironment(dir)));
   }

   static boolean isPythonEnvironment(Path dir) {
      return Files.isRegularFile(dir.resolve("pyvenv.cfg"));
   }

   static boolean isPolkaShop(Path dir) {
      Path manifest = dir.resolve("package.json");

      try {
         return Files.isRegularFile(dir.resolve("shop.js")) && Files.isRegularFile(manifest) && Files.size(manifest) <= 65536L
            ? isPolkaShopManifest(Files.readString(manifest))
            : false;
      } catch (IOException e) {
         return false;
      }
   }

   static boolean isPolkaShopManifest(String packageJson) {
      return packageJson != null && POLKA_SHOP_NAME.matcher(packageJson).find();
   }

   public static boolean sessionLogAllows(SolutionFileFilter.Profile profile, Path taskRoot, Path file, String sessionLogDirectory) {
      if (sessionLogDirectory == null) {
         return true;
      }

      String[] relative = loweredRelative(taskRoot, file);
      return relative == null || setOf(profile).sessionLogAllows(relative, sessionLogDirectory);
   }

   public static boolean binaryBySet(SolutionFileFilter.Profile profile, Path file) {
      Path name = file == null ? null : file.getFileName();
      return name != null && setOf(profile).extraBinary(name.toString());
   }

   static boolean isLockFile(String loweredFileName) {
      return loweredFileName != null && LOCK_FILES.matches(new String[]{loweredFileName}, null);
   }

   static boolean isQa2026AnswerJson(String[] loweredSegments) {
      return SubmitSets.QA_ANSWER_JSON.matches(loweredSegments, null);
   }

   static String[] lowered(Path taskRoot, Path file) {
      return loweredRelative(taskRoot, file);
   }

   private static String[] loweredRelative(Path taskRoot, Path file) {
      Path relative;
      if (taskRoot == null) {
         relative = file;
      } else {
         try {
            relative = taskRoot.relativize(file);
         } catch (IllegalArgumentException e) {
            return null;
         }

         if (relative.getNameCount() == 0 || "..".equals(relative.getName(0).toString())) {
            return null;
         }
      }

      String[] segments = new String[relative.getNameCount()];

      for (int i = 0; i < segments.length; i++) {
         segments[i] = relative.getName(i).toString().toLowerCase(Locale.ROOT);
      }

      return segments.length == 0 ? null : segments;
   }

   public enum Profile {
      DEFAULT(SubmitSets.DEFAULT),
      PYTHON_2026(SubmitSets.PYTHON_2026),
      JAVA_2026(SubmitSets.JAVA_2026),
      SHELL_2026(SubmitSets.SHELL_2026),
      QA_2026(SubmitSets.QA_2026),
      TYPESCRIPT_2026(SubmitSets.TYPESCRIPT_2026),
      DATA_ANALYTICS_2026(SubmitSets.DATA_ANALYTICS_2026),
      PHP_2026(SubmitSets.PHP_2026);

      private final SubmitSet set;

      Profile(SubmitSet set) {
         this.set = set;
      }

      public SubmitSet set() {
         return this.set;
      }
   }
}
