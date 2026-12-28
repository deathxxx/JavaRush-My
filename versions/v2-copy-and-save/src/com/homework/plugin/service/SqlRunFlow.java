package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.task.CourseCommand;
import com.homework.plugin.task.SqlRun;
import com.homework.plugin.task.SqlServers;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.ToolLookup;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.PluginUnload;
import com.intellij.credentialStore.CredentialAttributes;
import com.intellij.credentialStore.CredentialAttributesKt;
import com.intellij.execution.ExecutionException;
import com.intellij.execution.configurations.GeneralCommandLine;
import com.intellij.execution.process.CapturingProcessHandler;
import com.intellij.execution.process.ProcessOutput;
import com.intellij.ide.passwordSafe.PasswordSafe;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.SystemInfo;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class SqlRunFlow {
   private static final int PROBE_MILLIS = 15000;
   private static final int PASSWORD_ASKS = 3;
   static final String SERVER_NOTICE = "sql.server";

   private SqlRunFlow() {
   }

   private static void warn(Project project, String title, String body) {
      PluginNotifications.warnOnceIn(
         project, "sql.server", title, body, List.of(new PluginNotifications.Button(text("sql.settings"), () -> SqlSettings.open(project), true)), null
      );
   }

   public static void start(Task task, Path folder, String startedBy) {
      Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
      if (project != null && !project.isDisposed() && task != null) {
         CourseCommandRunner.starts(project).launch("sql-prepare|" + folder, done -> ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
               prepare(project, task, folder, startedBy);
            } catch (RuntimeException | LinkageError failure) {
               log().log(Level.INFO, "SQL run was not prepared: " + task.getKey(), failure);
               String text = String.format(text("command.failed"), "psql");
               onEdt(() -> {
                  PluginNotifications.warn(HtmlSafeText.escape(task.getTitle()), text);
                  MentorRunWatch.expect(project, task, false, startedBy);
                  MentorRunWatch.refused(project, "start_failed", task.getTitle(), text);
               });
            } finally {
               onEdt(done);
            }
         }));
      }
   }

   private static void prepare(Project project, Task task, Path folder, String startedBy) {
      if (folder != null && Files.isRegularFile(folder.resolve("solution.sql"))) {
         SqlRun.Marks marks = SqlRun.marks(head(folder.resolve("solution.sql")));
         String taskDatabase = SqlRun.taskDatabase(
            ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("product")
         );
         SqlRun.Database database = SqlRun.database(marks, Files.isRegularFile(folder.resolve("init.sql")), taskDatabase);
         String title = text("action.run") + ": " + task.getTitle();
         ToolLookup.Machine machine = CourseCommandRunner.lookupMachine(new GeneralCommandLine().getEffectiveEnvironment());
         SqlServers servers = SqlSettings.read();
         String tool = SqlSettings.program("psql", machine);
         String psql = ToolLookup.find(tool, machine, folder.toString());
         if (psql == null) {
            SqlRun.Server server = marks.vector() ? SqlRun.Server.VECTOR : SqlRun.Server.OWN;
            launch(project, task, command(title, folder, tool, server, servers.address(server), database, null, null, true, null), startedBy);
         } else {
            SqlRunFlow.Connection own = marks.vector() ? null : connect(project, psql, folder, SqlRun.Server.OWN, servers.own(), taskDatabase);
            if (!marks.vector() && own == null) {
               cancelled(project, task, startedBy);
            } else {
               SqlRunFlow.Connection vector = null;
               if (SqlRun.asksVector(marks, own == null ? null : own.probe())) {
                  vector = connect(project, psql, folder, SqlRun.Server.VECTOR, servers.vector(), taskDatabase);
                  if (vector == null) {
                     cancelled(project, task, startedBy);
                     return;
                  }
               }

               SqlRun.Server server = SqlRun.pick(marks, own == null ? null : own.probe(), vector == null ? null : vector.probe());
               if (server == null) {
                  String title19 = String.format(text("sql.pg.missing.title"), marks.pg());
                  String body = String.format(text("sql.pg.missing"), marks.pg(), state(own), state(vector));
                  onEdt(() -> {
                     warn(project, title19, body);
                     MentorRunWatch.expect(project, task, false, startedBy);
                     MentorRunWatch.refused(project, "tool_missing", title19, body);
                  });
               } else {
                  SqlRunFlow.Connection chosen = server == SqlRun.Server.VECTOR ? vector : own;
                  SqlRun.Address address = servers.address(server);
                  if (chosen.probe().outcome() == SqlRun.Outcome.NOT_RUNNING) {
                     String down = String.format(text("sql.down"), HtmlSafeText.escape(address.shown()));
                     onEdt(() -> warn(project, text("sql.down.title"), down));
                  } else if (SqlRun.refused(chosen.probe())) {
                     String refused = String.format(text("sql.refused"), HtmlSafeText.escape(address.user()), HtmlSafeText.escape(address.shown()));
                     onEdt(() -> warn(project, text("sql.refused.title"), refused));
                  } else {
                     onEdt(() -> PluginNotifications.expire("sql.server"));
                  }

                  String pgLine = marks.pg() != null && !marks.vector() && server == SqlRun.Server.VECTOR
                     ? String.format(text("sql.pg.vector"), marks.pg(), state(own))
                     : null;
                  CourseCommand command = command(
                     title, folder, tool, server, address, database, chosen.probe(), chosen.password(), chosen.englishMessages(), pgLine
                  );
                  if (SqlRun.asksSessions(database, chosen.probe())) {
                     String question = String.format(text("sql.sessions"), database.name(), chosen.probe().sessions());
                     onEdt(
                        () -> {
                           if (!project.isDisposed()) {
                              int answer = Messages.showYesNoDialog(
                                 project, question, text("sql.sessions.title"), text("sql.sessions.recreate"), text("button.cancel"), Messages.getWarningIcon()
                              );
                              if (answer == 0) {
                                 run(project, task, command, startedBy);
                              } else {
                                 MentorRunWatch.expect(project, task, false, startedBy);
                                 MentorRunWatch.refused(project, "start_failed", text("sql.sessions.title"), text("sql.cancelled"));
                              }
                           }
                        }
                     );
                  } else {
                     launch(project, task, command, startedBy);
                  }
               }
            }
         }
      } else {
         onEdt(() -> {
            PluginNotifications.inform(text("sql.no.solution.title"), text("sql.no.solution"));
            MentorRunWatch.expect(project, task, false, startedBy);
            MentorRunWatch.refused(project, "no_entry", text("sql.no.solution.title"), text("sql.no.solution"));
         });
      }
   }

   private static CourseCommand command(
      String title,
      Path folder,
      String tool,
      SqlRun.Server server,
      SqlRun.Address address,
      SqlRun.Database database,
      SqlRun.Probe probe,
      String password,
      boolean english,
      String pgLine
   ) {
      String shown = String.format(text(server == SqlRun.Server.VECTOR ? "sql.server.vector" : "sql.server.own"), address.shown());

      String key = switch (database.base()) {
         case TASK -> "sql.db.task";
         case STUDENT -> "sql.db.student";
         case POSTGRES -> "sql.db.postgres";
      };
      List<String> header = new ArrayList<>();
      header.add(String.format(text(key), database.name(), shown));
      if (pgLine != null) {
         header.add(pgLine);
      }

      if (database.recreated() && SqlRun.icuMissing(probe)) {
         header.add(text("sql.icu.missing"));
      }

      return new CourseCommand(
         title,
         folder.toString(),
         SqlRun.with(tool, SqlRun.steps(address, database, probe)),
         SqlRun.env(password, english),
         SqlRun.outputCharset(probe, SqlRunFlow::systemEncoding),
         false,
         header,
         SqlRun.quietSteps(database),
         text("sql.prepare.failed")
      );
   }

   private static SqlRunFlow.Connection connect(Project project, String psql, Path folder, SqlRun.Server server, SqlRun.Address address, String taskDatabase) {
      String password = SqlRunFlow.SqlPasswords.get(address);
      boolean english = true;
      boolean entered = false;
      int asked = 0;

      while (true) {
         SqlRun.Probe probe = probe(psql, folder, address, taskDatabase, password, english);
         SqlRun.Next next = SqlRun.afterProbe(probe, english, asked, 3);
         if (next == SqlRun.Next.RETRY_PLAIN) {
            english = false;
         } else {
            if (next == SqlRun.Next.DONE) {
               if (SqlRun.keepsPassword(probe, entered)) {
                  SqlRunFlow.SqlPasswords.set(address, password);
               }

               return new SqlRunFlow.Connection(probe, password, english);
            }

            String key = passwordQuestion(server, password);
            String question = String.format(text(key), address.user(), address.shown());
            AtomicReference<String> answer = new AtomicReference<>();
            ApplicationManager.getApplication().invokeAndWait(() -> {
               if (!project.isDisposed() && !PluginUnload.unloading()) {
                  answer.set(Messages.showPasswordDialog(project, question, text("sql.password.title"), null));
               }
            });
            if (answer.get() == null) {
               return null;
            }

            password = answer.get();
            entered = true;
            asked++;
         }
      }
   }

   static String passwordQuestion(SqlRun.Server server, String rejected) {
      return rejected != null ? "sql.password.wrong" : (server == SqlRun.Server.VECTOR ? "sql.password.vector" : "sql.password");
   }

   private static String systemEncoding() {
      String system = System.getProperty("sun.jnu.encoding.sys");
      if (system != null) {
         return system;
      } else {
         return SystemInfo.isWindows
            ? "windows-" + RegExport.read("HKLM\\SYSTEM\\CurrentControlSet\\Control\\Nls\\CodePage", "ACP")
            : System.getProperty("native.encoding");
      }
   }

   private static SqlRun.Probe probe(String psql, Path folder, SqlRun.Address address, String taskDatabase, String password, boolean english) {
      List<String> argv = new ArrayList<>(SqlRun.probe(address, taskDatabase));
      argv.set(0, psql);
      GeneralCommandLine line = new GeneralCommandLine(argv)
         .withWorkingDirectory(folder)
         .withEnvironment(SqlRun.env(password, english))
         .withCharset(StandardCharsets.UTF_8);

      try {
         ProcessOutput output = new CapturingProcessHandler(line).runProcess(15000);
         return SqlRun.probe(output.getExitCode(), output.getStdout(), output.getStderr(), output.isTimeout(), password != null && !password.isEmpty());
      } catch (ExecutionException | RuntimeException failure) {
         log().log(Level.INFO, "SQL probe did not start: " + address.shown(), failure);
         return SqlRun.Probe.failed(SqlRun.Outcome.OTHER, String.valueOf(failure.getMessage()));
      }
   }

   private static String state(SqlRunFlow.Connection connection) {
      if (connection == null) {
         return text("sql.state.unasked");
      }

      return switch (connection.probe().outcome()) {
         case OK -> String.format(text("sql.state.version"), connection.probe().major());
         case NOT_RUNNING -> text("sql.state.down");
         default -> text("sql.state.refused");
      };
   }

   static String head(Path solution) {
      try (InputStream in = Files.newInputStream(solution)) {
         return new String(in.readNBytes(8192), StandardCharsets.UTF_8);
      } catch (IOException | RuntimeException unreadable) {
         return null;
      }
   }

   private static void cancelled(Project project, Task task, String startedBy) {
      onEdt(() -> {
         MentorRunWatch.expect(project, task, false, startedBy);
         MentorRunWatch.refused(project, "start_failed", text("sql.password.title"), text("sql.cancelled"));
      });
   }

   private static void launch(Project project, Task task, CourseCommand command, String startedBy) {
      onEdt(() -> run(project, task, command, startedBy));
   }

   private static void run(Project project, Task task, CourseCommand command, String startedBy) {
      MentorRunWatch.expectCommand(project, task, command, startedBy);
      CourseCommandRunner.run(project, command);
   }

   private static void onEdt(Runnable action) {
      ApplicationManager.getApplication().invokeLater(action, PluginUnload.EXPIRED);
   }

   private static String text(String key) {
      return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString(key);
   }

   private static Logger log() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }

   private record Connection(SqlRun.Probe probe, String password, boolean englishMessages) {
   }

   static final class SqlPasswords {
      private static final Map<SqlRun.Address, String> SESSION = new ConcurrentHashMap<>();

      private SqlPasswords() {
      }

      static CredentialAttributes attributes(SqlRun.Address address) {
         return new CredentialAttributes(
            CredentialAttributesKt.generateServiceName("Course PostgreSQL", address.user() + "@" + address.host() + ":" + address.port()), address.user()
         );
      }

      static String get(SqlRun.Address address) {
         String remembered = SESSION.get(address);
         if (remembered != null) {
            return remembered;
         }

         try {
            return PasswordSafe.getInstance().getPassword(attributes(address));
         } catch (RuntimeException unreadable) {
            SqlRunFlow.log().log(Level.INFO, "PostgreSQL password was not read: " + address.shown(), unreadable);
            return null;
         }
      }

      static void set(SqlRun.Address address, String password) {
         SESSION.put(address, password);

         try {
            PasswordSafe.getInstance().setPassword(attributes(address), password);
         } catch (RuntimeException unwritable) {
            SqlRunFlow.log().log(Level.INFO, "PostgreSQL password was not saved: " + address.shown(), unwritable);
         }
      }
   }
}
