package com.homework.plugin.task;

import com.intellij.util.execution.ParametersListUtil;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public final class GradleUtf8Output {
   public static final String STDOUT_UTF8 = "-Dstdout.encoding=UTF-8";
   public static final String STDERR_UTF8 = "-Dstderr.encoding=UTF-8";
   public static final String DELEGATED_VM_PARAMETERS = "-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8";
   public static final String INIT_SCRIPT_NAME = "utf8-output.init.gradle";
   public static final String INIT_SCRIPT_OPTION = "--init-script";

   private GradleUtf8Output() {
   }

   public static String initScript() {
      return "// Written by the course IDE plugin: the output of a program run through Gradle (run, bootRun) goes\n// to the IDE Run window in UTF-8. Without it the program writes in the system code page (cp1251 on\n// Russian Windows), and the IDE shows Cyrillic as garbage. Rewritten by the plugin; edits are lost.\nallprojects {\n    tasks.withType(JavaExec).configureEach {\n        jvmArgs('-Dstdout.encoding=UTF-8', '-Dstderr.encoding=UTF-8')\n    }\n}\n";
   }

   public static Path initScriptPath(String userHome, String projectRoot) {
      return Path.of(userHome, projectRoot, "gradle", "utf8-output.init.gradle");
   }

   public static String scriptParameters(String existing, String initScriptPath) {
      String path = initScriptPath == null ? null : initScriptPath.replace('\\', '/');
      if (path != null && path.indexOf(34) >= 0) {
         return existing;
      }

      List<String> tokens = ParametersListUtil.parse(existing == null ? "" : existing, true, true);
      List<String> kept = new ArrayList<>();
      int ours = 0;
      boolean same = true;

      for (int i = 0; i < tokens.size(); i++) {
         String token = tokens.get(i);
         String value = null;
         boolean pair = false;
         if (("--init-script".equals(token) || "-I".equals(token)) && i + 1 < tokens.size()) {
            value = unquote(tokens.get(i + 1));
            pair = true;
         } else if (token.startsWith("--init-script=")) {
            value = unquote(token.substring("--init-script".length() + 1));
         }

         if (value != null && isOurScript(value)) {
            ours++;
            same &= value.replace('\\', '/').equals(path);
            if (pair) {
               i++;
            }
         } else {
            kept.add(token);
         }
      }

      if (path == null ? ours != 0 : ours != 1 || !same) {
         if (path != null) {
            kept.add("--init-script");
            kept.add("\"" + path + "\"");
         }

         return String.join(" ", kept);
      } else {
         return existing;
      }
   }

   public static boolean writeIfChanged(Path file, String text) throws IOException {
      if (Files.isRegularFile(file) && text.equals(Files.readString(file, StandardCharsets.UTF_8))) {
         return false;
      }

      Path dir = file.toAbsolutePath().getParent();
      Files.createDirectories(dir);
      Path temp = Files.createTempFile(dir, file.getFileName().toString(), ".tmp");

      try {
         Files.writeString(temp, text, StandardCharsets.UTF_8);

         try {
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(temp);
      }

      return true;
   }

   public static GradleUtf8Output.Ensured ensureInitScript(Path script, GradleUtf8Output.Write write) {
      boolean written = false;
      IOException failure = null;

      try {
         written = write.write(script, initScript());
      } catch (IOException e) {
         failure = e;
      }

      return new GradleUtf8Output.Ensured(Files.isRegularFile(script) ? script.toString() : null, written, failure);
   }

   private static boolean isOurScript(String path) {
      String normalized = path.replace('\\', '/');
      return normalized.equals("utf8-output.init.gradle") || normalized.endsWith("/utf8-output.init.gradle");
   }

   private static String unquote(String token) {
      if (token.length() >= 2) {
         char first = token.charAt(0);
         if ((first == '"' || first == '\'') && token.charAt(token.length() - 1) == first) {
            return token.substring(1, token.length() - 1);
         }
      }

      return token;
   }

   public record Ensured(String path, boolean written, IOException failure) {
   }

   @FunctionalInterface
   public interface Write {
      boolean write(Path var1, String var2) throws IOException;
   }
}
