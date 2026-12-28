package com.homework.plugin.mentor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.service.shared.SharedFiles;
import com.homework.plugin.task.Task;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ApplicationNamesInfo;
import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.util.SystemInfo;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;
import java.util.logging.Level;
import org.jetbrains.ide.BuiltInServerManager;

public final class MentorAnnounce {
   private static final ObjectMapper MAPPER = new ObjectMapper();
   private static final String TOKEN = MentorApi.newToken();
   private static final long PID = ProcessHandle.current().pid();
   private static volatile int port = -1;
   private static volatile Instant lastActive = Instant.now();
   private static volatile boolean swept;
   private static volatile boolean closing;

   private MentorAnnounce() {
   }

   static String token() {
      return TOKEN;
   }

   static boolean enabled() {
      return MentorCheckFile.enabled(System.getProperty("javarush.plugin.mentor-files"));
   }

   public static void activated() {
      lastActive = Instant.now();
      refreshLater();
   }

   public static void refreshLater() {
      if (enabled() && !closing && !PluginUnload.unloading()) {
         try {
            ApplicationManager.getApplication().executeOnPooledThread(MentorAnnounce::refresh);
         } catch (RuntimeException | LinkageError e) {
            info("Mentor announce is not scheduled", e);
         }
      }
   }

   static synchronized void refresh() {
      if (enabled() && !closing && !PluginUnload.unloading()) {
         try {
            if (port < 0) {
               port = BuiltInServerManager.getInstance().waitForStart().getPort();
            }

            Path file = fileFor(Path.of(System.getProperty("user.home")), SharedFiles.directoryName(), PID);
            if (!swept) {
               swept = true;
               sweepDead(file.getParent(), PID, pid -> ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false));
            }

            MentorCheckFile.writeAtomically(file, render(current(true)));
         } catch (IOException | RuntimeException | LinkageError e) {
            info("Mentor announce is not written", e);
         }
      }
   }

   public static void closing() {
      closing = true;
      remove();
   }

   public static synchronized void remove() {
      try {
         Files.deleteIfExists(fileFor(Path.of(System.getProperty("user.home")), SharedFiles.directoryName(), PID));
      } catch (IOException | RuntimeException | LinkageError e) {
         info("Mentor announce is not removed", e);
      }
   }

   static String info() {
      return render(current(false));
   }

   private static MentorAnnounce.Announce current(boolean withToken) {
      CheckRecord.Plugin plugin = MentorCheckFile.plugin();
      List<String> roots = new ArrayList<>();

      for (Project project : ProjectManager.getInstance().getOpenProjects()) {
         if (!project.isDisposed() && !project.isDefault() && project.getBasePath() != null) {
            roots.add(project.getBasePath());
         }
      }

      Task task = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).peekCurrentTask();
      String dir = null;
      if (task != null) {
         TaskFilesService files = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
            .getService(TaskFilesService.class);
         dir = files == null ? null : files.getTaskFilesRootPath(task).toString();
      }

      return new MentorAnnounce.Announce(
         port,
         withToken ? TOKEN : null,
         PID,
         plugin.product(),
         plugin.productVersion(),
         plugin.version(),
         plugin.brand(),
         launcher(PathManager.getHomePath(), ApplicationNamesInfo.getInstance().getScriptName(), SystemInfo.isMac, SystemInfo.isWindows),
         roots,
         task == null ? null : task.getKey(),
         dir,
         lastActive
      );
   }

   static String render(MentorAnnounce.Announce announce) {
      ObjectNode root = MAPPER.createObjectNode();
      root.put("code", "OK");
      root.put("apiVersion", 1);
      ArrayNode capabilities = root.putArray("capabilities");
      MentorApi.CAPABILITIES.forEach(capabilities::add);
      root.put("port", announce.port());
      if (announce.token() != null) {
         root.put("token", announce.token());
      }

      root.put("pid", announce.pid());
      root.put("product", announce.product());
      root.put("productVersion", announce.productVersion());
      root.put("pluginVersion", announce.pluginVersion());
      root.put("brand", announce.brand());
      root.put("launcher", announce.launcher());
      ArrayNode roots = root.putArray("projectRoots");
      announce.projectRoots().forEach(roots::add);
      if (announce.currentTaskKey() == null) {
         root.putNull("currentTask");
      } else {
         root.putObject("currentTask").put("key", announce.currentTaskKey()).put("dir", announce.currentTaskDir());
      }

      root.put("lastActive", CheckRecord.stamp(announce.lastActive()));
      root.put("layout", "tasks");
      return MentorApi.render(root) + "\n";
   }

   static Path fileFor(Path home, String sharedDirectory, long pid) {
      return home.resolve(sharedDirectory).resolve("ide").resolve(pid + ".json");
   }

   static void sweepDead(Path dir, long self, LongPredicate alive) {
      if (dir != null && Files.isDirectory(dir)) {
         try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "*.json")) {
            for (Path file : files) {
               String name = file.getFileName().toString();
               String digits = name.substring(0, name.length() - ".json".length());
               if (digits.matches("\\d{1,19}")) {
                  long pid;
                  try {
                     pid = Long.parseLong(digits);
                  } catch (NumberFormatException tooBig) {
                     continue;
                  }

                  if (pid != self && !alive.test(pid)) {
                     Files.deleteIfExists(file);
                  }
               }
            }
         } catch (IOException | RuntimeException var15) {
         }
      }
   }

   static String launcher(String home, String script, boolean mac, boolean windows) {
      if (home != null && script != null) {
         Path base = Path.of(home);

         for (Path candidate : mac
            ? List.of(base.resolve("MacOS").resolve(script))
            : (
               windows
                  ? List.of(base.resolve("bin").resolve(script + "64.exe"))
                  : List.of(base.resolve("bin").resolve(script), base.resolve("bin").resolve(script + ".sh"))
            )) {
            if (Files.isRegularFile(candidate)) {
               return candidate.toString();
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static void info(String message, Throwable e) {
      try {
         ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger().log(Level.INFO, message, e);
      } catch (RuntimeException | LinkageError var3) {
      }
   }

   static {
      PluginUnload.onUnload(MentorAnnounce::remove);
   }

   record Announce(
      int port,
      String token,
      long pid,
      String product,
      String productVersion,
      String pluginVersion,
      String brand,
      String launcher,
      List<String> projectRoots,
      String currentTaskKey,
      String currentTaskDir,
      Instant lastActive
   ) {
   }
}
