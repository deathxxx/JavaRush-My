package com.homework.plugin.task;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JavaRunSetup {
   public static final String BOOT_RUN = "bootRun";
   public static final String RUN = "run";
   public static final String BUILD = "build";
   static final int FIRST_ERROR_MAX = 200;
   static final String COMPILER_PREFIX = "java:";
   private static final Pattern PLUGINS_BLOCK = Pattern.compile("(?<![\\w.$])plugins\\s*\\{");
   private static final Pattern SPRING_ID = Pattern.compile("[\"']org\\.springframework\\.boot[\"']");
   private static final Pattern APPLY_SPRING = Pattern.compile(
      "apply\\s*\\(\\s*plugin\\s*=\\s*[\"']org\\.springframework\\.boot[\"']|apply\\s+plugin\\s*:\\s*[\"']org\\.springframework\\.boot[\"']"
   );
   private static final Pattern PAPER = Pattern.compile("io\\.papermc|paper-api");
   private static final Pattern APPLICATION_IN_PLUGINS = Pattern.compile("(?<![\\w.$\"'-])application(?![\\w.$\"'-])|id\\s*\\(?\\s*[\"']application[\"']");
   private static final Pattern APPLY_APPLICATION = Pattern.compile(
      "apply\\s*\\(\\s*plugin\\s*=\\s*[\"']application[\"']|apply\\s+plugin\\s*:\\s*[\"']application[\"']"
   );
   public static final String RESULT_BALLOON = "run.result";
   public static final String MAIN_CLASS_VM_PARAMETERS = "-Dfile.encoding=UTF-8";
   static final String LINK_HINT_FALLBACK = "build.gradle";

   private JavaRunSetup() {
   }

   public static boolean useTaskFolderAsWorkingDir(String normalizedKey) {
      return TaskKey.isJava2026(normalizedKey);
   }

   public static JavaRunSetup.AfterCompile afterCompile(String normalizedKey, boolean aborted, int errors) {
      if (errors > 0) {
         return JavaRunSetup.AfterCompile.EXPLAIN_ERRORS;
      } else if (!TaskKey.isJava2026(normalizedKey)) {
         return JavaRunSetup.AfterCompile.RUN;
      } else {
         return aborted ? JavaRunSetup.AfterCompile.STAY_SILENT : JavaRunSetup.AfterCompile.RUN;
      }
   }

   public static JavaRunSetup.GradleKind kindOf(String buildScript) {
      if (buildScript != null && !buildScript.isEmpty()) {
         String code = withoutComments(buildScript);
         String plugins = pluginsBlocks(code);
         if (SPRING_ID.matcher(plugins).find() || APPLY_SPRING.matcher(code).find()) {
            return JavaRunSetup.GradleKind.SPRING_BOOT;
         } else if (PAPER.matcher(code).find()) {
            return JavaRunSetup.GradleKind.PAPER;
         } else {
            return !APPLICATION_IN_PLUGINS.matcher(plugins).find() && !APPLY_APPLICATION.matcher(code).find()
               ? JavaRunSetup.GradleKind.PLAIN
               : JavaRunSetup.GradleKind.APPLICATION;
         }
      } else {
         return JavaRunSetup.GradleKind.PLAIN;
      }
   }

   public static JavaRunSetup.Route route(
      String normalizedKey,
      String buildScript,
      boolean autoLinkEnabled,
      boolean gradleSupport,
      boolean linked,
      boolean linking,
      BooleanSupplier mainInOwnModule,
      boolean debug
   ) {
      if (!TaskKey.isJava2026(normalizedKey)) {
         return JavaRunSetup.Route.LEGACY;
      }

      if (buildScript == null) {
         return JavaRunSetup.Route.MAIN_CLASS;
      }

      boolean managed = autoLinkEnabled && Java2026Gradle.autoManaged(normalizedKey);
      if (!gradleSupport) {
         return managed ? JavaRunSetup.Route.EXPLAIN_NO_GRADLE : JavaRunSetup.Route.MAIN_CLASS;
      }

      if (!linked) {
         if (linking) {
            return JavaRunSetup.Route.EXPLAIN_LINKING;
         } else if (managed) {
            return JavaRunSetup.Route.EXPLAIN_NOT_LINKED;
         } else {
            return Java2026Gradle.autoManaged(normalizedKey) ? JavaRunSetup.Route.MAIN_CLASS : JavaRunSetup.Route.EXPLAIN_LINK_YOURSELF;
         }
      } else {
         return switch (kindOf(buildScript)) {
            case SPRING_BOOT -> JavaRunSetup.Route.GRADLE_BOOT_RUN;
            case PAPER -> debug ? JavaRunSetup.Route.EXPLAIN_PAPER_DEBUG : JavaRunSetup.Route.GRADLE_BUILD;
            case APPLICATION -> JavaRunSetup.Route.GRADLE_RUN;
            case PLAIN -> mainInOwnModule != null && mainInOwnModule.getAsBoolean()
               ? JavaRunSetup.Route.IDE_DELEGATED_MAIN
               : (linking ? JavaRunSetup.Route.EXPLAIN_LINKING : JavaRunSetup.Route.GRADLE_BUILD);
         };
      }
   }

   public static String gradleTask(JavaRunSetup.Route route) {
      if (route == null) {
         return null;
      }

      return switch (route) {
         case GRADLE_BOOT_RUN -> "bootRun";
         case GRADLE_RUN -> "run";
         case GRADLE_BUILD -> "build";
         default -> null;
      };
   }

   public static String buildScript(String kts, String groovy, boolean settingsPresent) {
      if (kts != null && groovy != null) {
         return kts + "\n" + groovy;
      } else if (kts != null) {
         return kts;
      } else if (groovy != null) {
         return groovy;
      } else {
         return settingsPresent ? "" : null;
      }
   }

   public static String builtJar(List<JavaRunSetup.JarFile> files) {
      if (files == null) {
         return null;
      }

      JavaRunSetup.JarFile best = null;

      for (JavaRunSetup.JarFile file : files) {
         if (file != null && file.name() != null) {
            String name = file.name().toLowerCase(Locale.ROOT);
            if (name.endsWith(".jar")
               && !name.endsWith("-plain.jar")
               && !name.endsWith("-sources.jar")
               && !name.endsWith("-javadoc.jar")
               && (
                  best == null
                     || file.lastModified() > best.lastModified()
                     || file.lastModified() == best.lastModified() && file.name().compareTo(best.name()) < 0
               )) {
               best = file;
            }
         }
      }

      return best == null ? null : best.name();
   }

   public static String firstError(String fileName, String message) {
      String text = message == null ? "" : message.strip();
      int newline = text.indexOf(10);
      if (newline >= 0) {
         text = text.substring(0, newline).strip();
      }

      if (text.startsWith("java:")) {
         text = text.substring("java:".length()).strip();
      }

      String file = fileName != null && !fileName.isBlank() ? fileName.strip() : null;
      String joined = file == null ? text : (text.isEmpty() ? file : file + ": " + text);
      if (joined.isEmpty()) {
         return "…";
      } else {
         return joined.length() > 200 ? joined.substring(0, 200).strip() + "…" : joined;
      }
   }

   public static String configurationName(String title, String gradleTask) {
      return title + " (" + gradleTask + ")";
   }

   public static String reuse(List<JavaRunSetup.Configuration> existing, String stableName, String gradleTask) {
      if (existing != null && gradleTask != null) {
         String other = null;

         for (JavaRunSetup.Configuration configuration : existing) {
            if (configuration != null && !configuration.temporary() && configuration.sameFolder() && List.of(gradleTask).equals(configuration.tasks())) {
               if (configuration.name() != null && configuration.name().equals(stableName)) {
                  return configuration.name();
               }

               if (other == null) {
                  other = configuration.name();
               }
            }
         }

         return other;
      } else {
         return null;
      }
   }

   public static String freeName(Collection<String> taken, String stableName) {
      if (taken != null && taken.contains(stableName)) {
         int n = 2;

         while (true) {
            String candidate = stableName + " (" + n + ")";
            if (!taken.contains(candidate)) {
               return candidate;
            }

            n++;
         }
      } else {
         return stableName;
      }
   }

   public static String outcomeBalloon(boolean newerClick, String folder) {
      return newerClick ? "run.result:" + folder : "run.result";
   }

   static String withoutComments(String code) {
      StringBuilder out = new StringBuilder(code.length());
      int i = 0;
      int n = code.length();

      while (i < n) {
         char c = code.charAt(i);
         char next = i + 1 < n ? code.charAt(i + 1) : '\u0000';
         if (c == '/' && next == '/') {
            while (i < n && code.charAt(i) != '\n') {
               i++;
            }
         } else if (c == '/' && next == '*') {
            int end = code.indexOf("*/", i + 2);
            i = end < 0 ? n : end + 2;
            out.append(' ');
         } else if (code.startsWith("\"\"\"", i)) {
            int end = code.indexOf("\"\"\"", i + 3);
            int stop = end < 0 ? n : end + 3;
            out.append(code, i, stop);
            i = stop;
         } else if (c != '"' && c != '\'') {
            out.append(c);
            i++;
         } else {
            int j = i + 1;

            while (j < n && code.charAt(j) != c && code.charAt(j) != '\n') {
               j += code.charAt(j) == '\\' ? 2 : 1;
            }

            int stop = Math.min(n, j + 1);
            out.append(code, i, stop);
            i = stop;
         }
      }

      return out.toString();
   }

   static String pluginsBlocks(String code) {
      StringBuilder blocks = new StringBuilder();
      Matcher m = PLUGINS_BLOCK.matcher(code);
      int from = 0;

      label33:
      while (m.find(from)) {
         int open = m.end() - 1;
         int depth = 0;
         int close = code.length();

         for (int i = open; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{') {
               depth++;
            } else if (c == '}') {
               if (--depth == 0) {
                  close = i;
                  blocks.append(code, open + 1, close).append('\n');
                  from = Math.min(code.length(), close + 1);
                  if (from >= code.length()) {
                     return blocks.toString();
                  }
                  continue label33;
               }
            }
         }
         break;
      }

      return blocks.toString();
   }

   public static List<String> expiredByClick(String folder) {
      return folder == null ? List.of("run.result") : List.of("run.result", outcomeBalloon(true, folder));
   }

   public static void onCompiled(JavaRunSetup.AfterCompile next, Runnable run, Runnable explainErrors) {
      if (next == JavaRunSetup.AfterCompile.RUN) {
         run.run();
      } else if (next == JavaRunSetup.AfterCompile.EXPLAIN_ERRORS) {
         explainErrors.run();
      }
   }

   public static String linkHintScript(Collection<String> namesInFolder) {
      String script = Java2026Gradle.scriptToLink(namesInFolder);
      return script != null ? script : "build.gradle";
   }

   public enum AfterCompile {
      RUN,
      EXPLAIN_ERRORS,
      STAY_SILENT;
   }

   public record Configuration(String name, boolean sameFolder, List<String> tasks, boolean temporary) {
   }

   public enum GradleKind {
      SPRING_BOOT,
      PAPER,
      APPLICATION,
      PLAIN;
   }

   public record JarFile(String name, long lastModified) {
   }

   public enum Route {
      LEGACY,
      MAIN_CLASS,
      IDE_DELEGATED_MAIN,
      GRADLE_BOOT_RUN,
      GRADLE_RUN,
      GRADLE_BUILD,
      EXPLAIN_NO_GRADLE,
      EXPLAIN_NOT_LINKED,
      EXPLAIN_LINKING,
      EXPLAIN_PAPER_DEBUG,
      EXPLAIN_LINK_YOURSELF;
   }
}
