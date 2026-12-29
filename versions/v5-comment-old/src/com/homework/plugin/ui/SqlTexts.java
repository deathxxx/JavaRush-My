package com.homework.plugin.ui;

import java.util.List;

public final class SqlTexts {
   public static final String DB_TASK = "sql.db.task";
   public static final String DB_STUDENT = "sql.db.student";
   public static final String DB_POSTGRES = "sql.db.postgres";
   public static final String SERVER_OWN = "sql.server.own";
   public static final String SERVER_VECTOR = "sql.server.vector";
   public static final String PG_VECTOR = "sql.pg.vector";
   public static final String ICU_MISSING = "sql.icu.missing";
   public static final String PREPARE_FAILED = "sql.prepare.failed";
   public static final String NO_SOLUTION_TITLE = "sql.no.solution.title";
   public static final String NO_SOLUTION = "sql.no.solution";
   public static final String PASSWORD_TITLE = "sql.password.title";
   public static final String PASSWORD = "sql.password";
   public static final String PASSWORD_VECTOR = "sql.password.vector";
   public static final String PASSWORD_WRONG = "sql.password.wrong";
   public static final String SESSIONS_TITLE = "sql.sessions.title";
   public static final String SESSIONS = "sql.sessions";
   public static final String SESSIONS_RECREATE = "sql.sessions.recreate";
   public static final String DOWN_TITLE = "sql.down.title";
   public static final String DOWN = "sql.down";
   public static final String PG_MISSING_TITLE = "sql.pg.missing.title";
   public static final String PG_MISSING = "sql.pg.missing";
   public static final String STATE_VERSION = "sql.state.version";
   public static final String STATE_DOWN = "sql.state.down";
   public static final String STATE_REFUSED = "sql.state.refused";
   public static final String STATE_UNASKED = "sql.state.unasked";
   public static final String CANCELLED = "sql.cancelled";
   public static final String REFUSED_TITLE = "sql.refused.title";
   public static final String REFUSED = "sql.refused";
   public static final String SETTINGS = "sql.settings";
   public static final String SETTINGS_HINT = "sql.settings.hint";
   public static final String SETTINGS_OWN = "sql.settings.own";
   public static final String SETTINGS_VECTOR = "sql.settings.vector";
   public static final String SETTINGS_HOST = "sql.settings.host";
   public static final String SETTINGS_PORT = "sql.settings.port";
   public static final String SETTINGS_USER = "sql.settings.user";
   public static final String SETTINGS_PSQL = "sql.settings.psql";
   public static final String SETTINGS_PSQL_AUTO = "sql.settings.psql.auto";
   public static final String SETTINGS_BAD_PORT = "sql.settings.bad.port";
   public static final String SETTINGS_BAD_PSQL = "sql.settings.bad.psql";
   public static final List<String> ALL = List.of(
      "sql.db.task",
      "sql.db.student",
      "sql.db.postgres",
      "sql.server.own",
      "sql.server.vector",
      "sql.pg.vector",
      "sql.icu.missing",
      "sql.prepare.failed",
      "sql.no.solution.title",
      "sql.no.solution",
      "sql.password.title",
      "sql.password",
      "sql.password.vector",
      "sql.password.wrong",
      "sql.sessions.title",
      "sql.sessions",
      "sql.sessions.recreate",
      "sql.down.title",
      "sql.down",
      "sql.pg.missing.title",
      "sql.pg.missing",
      "sql.state.version",
      "sql.state.down",
      "sql.state.refused",
      "sql.state.unasked",
      "sql.cancelled",
      "sql.refused.title",
      "sql.refused",
      "sql.settings",
      "sql.settings.hint",
      "sql.settings.own",
      "sql.settings.vector",
      "sql.settings.host",
      "sql.settings.port",
      "sql.settings.user",
      "sql.settings.psql",
      "sql.settings.psql.auto",
      "sql.settings.bad.port",
      "sql.settings.bad.psql"
   );
   public static final List<String> ONE_ARGUMENT = List.of(
      "sql.server.own", "sql.server.vector", "sql.down", "sql.pg.missing.title", "sql.state.version", "sql.settings.bad.psql"
   );
   public static final List<String> TWO_ARGUMENTS = List.of(
      "sql.db.task",
      "sql.db.student",
      "sql.db.postgres",
      "sql.pg.vector",
      "sql.password",
      "sql.password.vector",
      "sql.password.wrong",
      "sql.sessions",
      "sql.refused"
   );
   public static final List<String> THREE_ARGUMENTS = List.of("sql.pg.missing");

   private SqlTexts() {
   }
}
