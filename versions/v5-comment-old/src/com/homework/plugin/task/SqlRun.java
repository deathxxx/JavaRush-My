package com.homework.plugin.task;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SqlRun {
   public static final String SOLUTION = "solution.sql";
   public static final String INIT = "init.sql";
   static final int MARK_LINES = 5;
   static final int FORCE_SINCE = 130000;
   static final int ICU_SINCE = 150000;
   private static final Pattern MARK = Pattern.compile("^\\s*--\\s*javarush:\\s*(.*)$");
   private static final Pattern NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,62}");
   private static final Pattern PROBE_ROW = Pattern.compile("^\\s*(\\d+)\\|(\\d+)\\|(\\d+)\\s*$", 8);
   public static final SqlRun.Address OWN = new SqlRun.Address("localhost", 5432, "postgres");
   public static final SqlRun.Address VECTOR = new SqlRun.Address("localhost", 5433, "postgres");

   private SqlRun() {
   }

   public static SqlRun.Marks marks(String solutionHead) {
      if (solutionHead == null) {
         return SqlRun.Marks.NONE;
      }

      String db = null;
      boolean vector = false;
      Integer pg = null;
      String[] lines = solutionHead.split("\\R", -1);

      for (int i = 0; i < Math.min(5, lines.length); i++) {
         String line = i == 0 && lines[i].startsWith("\ufeff") ? lines[i].substring(1) : lines[i];
         Matcher mark = MARK.matcher(line);
         if (mark.matches()) {
            for (String pair : mark.group(1).trim().split("\\s+")) {
               int eq = pair.indexOf(61);
               if (eq > 0) {
                  String key = pair.substring(0, eq).toLowerCase(Locale.ROOT);
                  String value = pair.substring(eq + 1);
                  switch (key) {
                     case "db":
                        db = NAME.matcher(value).matches() ? value : db;
                        break;
                     case "server":
                        vector = vector || "vector".equalsIgnoreCase(value);
                        break;
                     case "pg":
                        pg = value.matches("\\d{1,3}") && Integer.parseInt(value) > 0 ? Integer.valueOf(value) : pg;
                  }
               }
            }
         }
      }

      return new SqlRun.Marks(db, vector, pg);
   }

   public static String taskDatabase(String product) {
      String brand = product == null ? "" : product.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
      return (brand.isEmpty() ? "javarush" : brand) + "_task";
   }

   public static SqlRun.Database database(SqlRun.Marks marks, boolean hasInit, String taskDatabase) {
      if (marks.db() != null) {
         return new SqlRun.Database(marks.db(), SqlRun.Base.STUDENT);
      } else {
         return hasInit ? new SqlRun.Database(taskDatabase, SqlRun.Base.TASK) : new SqlRun.Database("postgres", SqlRun.Base.POSTGRES);
      }
   }

   public static Map<String, String> env(String password, boolean englishMessages) {
      Map<String, String> env = new TreeMap<>();
      env.put("PGCLIENTENCODING", "UTF8");
      env.put("LC_MESSAGES", "C");
      env.put("LC_ALL", "");
      env.put("PGCONNECT_TIMEOUT", "10");
      if (englishMessages) {
         env.put("PGOPTIONS", "-c lc_messages=C");
      }

      if (password != null && !password.isEmpty()) {
         env.put("PGPASSWORD", password);
      }

      return env;
   }

   private static List<String> connect(SqlRun.Address address, String database) {
      return List.of("-h", address.host(), "-p", String.valueOf(address.port()), "-U", address.user(), "-d", database);
   }

   public static List<String> probe(SqlRun.Address address, String taskDatabase) {
      List<String> args = new ArrayList<>(List.of("psql", "-X", "-q", "-w", "-A", "-t"));
      args.addAll(connect(address, "postgres"));
      args.add("-c");
      args.add(
         "SELECT current_setting('server_version_num'), (SELECT count(*) FROM pg_collation WHERE collprovider = 'i'), (SELECT count(*) FROM pg_stat_activity WHERE backend_type = 'client backend' AND datname = '"
            + taskDatabase
            + "')"
      );
      return args;
   }

   public static SqlRun.Probe probe(int exit, String stdout, String stderr, boolean timeout) {
      return probe(exit, stdout, stderr, timeout, false);
   }

   public static SqlRun.Probe probe(int exit, String stdout, String stderr, boolean timeout, boolean passwordSent) {
      String error = stderr == null ? "" : stderr.trim();
      if (timeout) {
         return SqlRun.Probe.failed(SqlRun.Outcome.NOT_RUNNING, error);
      }

      if (exit == 0 && stdout != null) {
         Matcher row = PROBE_ROW.matcher(stdout);
         if (row.find()) {
            try {
               return new SqlRun.Probe(
                  SqlRun.Outcome.OK,
                  Integer.parseInt(row.group(1)),
                  Long.parseLong(row.group(2)) > 0L,
                  (int)Math.min(2147483647L, Long.parseLong(row.group(3))),
                  error
               );
            } catch (NumberFormatException huge) {
               return SqlRun.Probe.failed(SqlRun.Outcome.OTHER, error);
            }
         }
      }

      String lower = error.toLowerCase(Locale.ROOT);
      if (lower.contains("lc_messages")) {
         return SqlRun.Probe.failed(SqlRun.Outcome.LC_MESSAGES, error);
      } else if (lower.contains("password authentication failed") || lower.contains("no password supplied") || lower.contains("password retrieved from file")) {
         return SqlRun.Probe.failed(SqlRun.Outcome.PASSWORD, error);
      } else if (lower.contains("connection refused")
         || lower.contains("could not connect")
         || lower.contains("is the server running")
         || lower.contains("timeout expired")
         || lower.contains("starting up")
         || lower.contains("server closed the connection")
         || lower.contains("could not translate host name")) {
         return SqlRun.Probe.failed(SqlRun.Outcome.NOT_RUNNING, error);
      } else {
         return passwordSent && lower.contains("connection to server") && lower.contains("failed:")
            ? SqlRun.Probe.failed(SqlRun.Outcome.PASSWORD, error)
            : SqlRun.Probe.failed(SqlRun.Outcome.OTHER, error);
      }
   }

   public static boolean refused(SqlRun.Probe probe) {
      String error = probe.error() == null ? "" : probe.error().toLowerCase(Locale.ROOT);
      return probe.outcome() == SqlRun.Outcome.PASSWORD
         || probe.outcome() == SqlRun.Outcome.OTHER && error.contains("connection to server") && error.contains("failed:");
   }

   public static Charset outputCharset(SqlRun.Probe probe, Supplier<String> systemEncoding) {
      if (probe != null && refused(probe) && probe.error().indexOf(65533) >= 0) {
         try {
            return Charset.forName(systemEncoding.get());
         } catch (IllegalArgumentException unknown) {
            return StandardCharsets.UTF_8;
         }
      } else {
         return StandardCharsets.UTF_8;
      }
   }

   public static List<List<String>> with(String program, List<List<String>> steps) {
      return steps.stream().map(step -> {
         List<String> args = new ArrayList<>((Collection<? extends String>)step);
         args.set(0, program);
         return List.copyOf(args);
      }).toList();
   }

   public static SqlRun.Next afterProbe(SqlRun.Probe probe, boolean englishMessages, int asked, int maxAsks) {
      if (probe.outcome() == SqlRun.Outcome.LC_MESSAGES && englishMessages) {
         return SqlRun.Next.RETRY_PLAIN;
      } else {
         return probe.outcome() == SqlRun.Outcome.PASSWORD && asked < maxAsks ? SqlRun.Next.ASK_PASSWORD : SqlRun.Next.DONE;
      }
   }

   public static boolean keepsPassword(SqlRun.Probe probe, boolean entered) {
      return entered && probe.outcome() == SqlRun.Outcome.OK;
   }

   public static boolean asksSessions(SqlRun.Database database, SqlRun.Probe probe) {
      return database.recreated() && probe != null && probe.outcome() == SqlRun.Outcome.OK && probe.sessions() > 0;
   }

   public static SqlRun.Server pick(SqlRun.Marks marks, SqlRun.Probe own, SqlRun.Probe vector) {
      if (!marks.vector()) {
         if (marks.pg() != null && !fits(own, marks.pg())) {
            return fits(vector, marks.pg()) ? SqlRun.Server.VECTOR : null;
         } else {
            return SqlRun.Server.OWN;
         }
      } else {
         return marks.pg() != null && !fits(vector, marks.pg()) ? null : SqlRun.Server.VECTOR;
      }
   }

   public static boolean asksVector(SqlRun.Marks marks, SqlRun.Probe own) {
      return marks.vector() || marks.pg() != null && !fits(own, marks.pg());
   }

   private static boolean fits(SqlRun.Probe probe, int pg) {
      return probe != null && probe.outcome() == SqlRun.Outcome.OK && probe.major() >= pg;
   }

   public static List<String> recreate(SqlRun.Address address, String taskDatabase, SqlRun.Probe probe) {
      List<String> args = new ArrayList<>(List.of("psql", "-X", "-q", "-w", "-v", "ON_ERROR_STOP=1"));
      args.addAll(connect(address, "postgres"));
      int version = probe == null ? 0 : probe.version();
      args.addAll(
         List.of(
            "-c",
            "SET client_min_messages TO warning",
            "-c",
            "DROP DATABASE IF EXISTS " + taskDatabase + (version != 0 && version < 130000 ? "" : " WITH (FORCE)"),
            "-c",
            "CREATE DATABASE " + taskDatabase + " TEMPLATE template0" + (icuMissing(probe) ? "" : " LOCALE_PROVIDER icu ICU_LOCALE 'ru-RU'")
         )
      );
      return args;
   }

   public static boolean icuMissing(SqlRun.Probe probe) {
      return probe != null && probe.outcome() == SqlRun.Outcome.OK && (!probe.icu() || probe.version() < 150000);
   }

   public static List<String> init(SqlRun.Address address, String taskDatabase) {
      List<String> args = new ArrayList<>(List.of("psql", "-X", "-q", "-w", "-v", "ON_ERROR_STOP=1"));
      args.addAll(connect(address, taskDatabase));
      args.addAll(List.of("-c", "SET client_min_messages TO warning", "-f", "init.sql"));
      return args;
   }

   public static List<String> solution(SqlRun.Address address, String database) {
      List<String> args = new ArrayList<>(List.of("psql", "-X", "-q", "-w", "-A", "-F", "\t", "-P", "footer=off", "-v", "ON_ERROR_STOP=0"));
      args.addAll(connect(address, database));
      args.addAll(List.of("-f", "solution.sql"));
      return args;
   }

   public static List<List<String>> steps(SqlRun.Address address, SqlRun.Database database, SqlRun.Probe probe) {
      return !database.recreated()
         ? List.of(solution(address, database.name()))
         : List.of(recreate(address, database.name(), probe), init(address, database.name()), solution(address, database.name()));
   }

   public static int quietSteps(SqlRun.Database database) {
      return database.recreated() ? 2 : 0;
   }

   public record Address(String host, int port, String user) {
      public String shown() {
         return this.host + ":" + this.port;
      }
   }

   public enum Base {
      STUDENT,
      TASK,
      POSTGRES;
   }

   public record Database(String name, SqlRun.Base base) {
      public boolean recreated() {
         return this.base == SqlRun.Base.TASK;
      }
   }

   public record Marks(String db, boolean vector, Integer pg) {
      public static final SqlRun.Marks NONE = new SqlRun.Marks(null, false, null);
   }

   public enum Next {
      RETRY_PLAIN,
      ASK_PASSWORD,
      DONE;
   }

   public enum Outcome {
      OK,
      PASSWORD,
      NOT_RUNNING,
      LC_MESSAGES,
      OTHER;
   }

   public record Probe(SqlRun.Outcome outcome, int version, boolean icu, int sessions, String error) {
      public static SqlRun.Probe failed(SqlRun.Outcome outcome, String error) {
         return new SqlRun.Probe(outcome, 0, false, 0, error);
      }

      public int major() {
         return this.version / 10000;
      }
   }

   public enum Server {
      OWN,
      VECTOR;
   }
}
