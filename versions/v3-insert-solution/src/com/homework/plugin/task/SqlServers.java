package com.homework.plugin.task;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

public record SqlServers(SqlRun.Address own, SqlRun.Address vector, String psql) {
   public static final SqlServers DEFAULT = new SqlServers(SqlRun.OWN, SqlRun.VECTOR, "");

   public SqlRun.Address address(SqlRun.Server server) {
      return server == SqlRun.Server.VECTOR ? this.vector : this.own;
   }

   public static SqlRun.Address parse(String host, String port, String user, SqlRun.Address byDefault) {
      String number = trimmed(port);
      int parsed = byDefault.port();
      if (!number.isEmpty()) {
         if (!number.matches("[0-9]{1,5}")) {
            return null;
         }

         parsed = Integer.parseInt(number);
      }

      return parsed >= 1 && parsed <= 65535 ? new SqlRun.Address(orDefault(host, byDefault.host()), parsed, orDefault(user, byDefault.user())) : null;
   }

   public static SqlRun.Address stored(String host, String port, String user, SqlRun.Address byDefault) {
      SqlRun.Address address = parse(host, port, user, byDefault);
      return address == null ? byDefault : address;
   }

   public static String psqlFile(String text, ToolLookup.Os os, Predicate<String> isFile) {
      String path = trimmed(text);
      if (path.length() > 1 && path.startsWith("\"") && path.endsWith("\"")) {
         path = path.substring(1, path.length() - 1).strip();
      }

      if (!path.isEmpty() && ToolLookup.isAbsolute(path, os)) {
         String folder = !path.endsWith("/") && !path.endsWith("\\") ? path : path.substring(0, path.length() - 1);

         for (String candidate : List.of(path, folder + os.separator() + (os == ToolLookup.Os.WINDOWS ? "psql.exe" : "psql"))) {
            String name = candidate.substring(Math.max(candidate.lastIndexOf(47), candidate.lastIndexOf(92)) + 1);
            if (name.toLowerCase(Locale.ROOT).matches("psql(-?\\d+)?(\\.(exe|cmd|bat))?") && isFile.test(candidate)) {
               return candidate;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public String program(String tool, ToolLookup.Os os, Predicate<String> isFile) {
      String file = "psql".equals(tool) ? psqlFile(this.psql, os, isFile) : null;
      return file == null ? tool : file;
   }

   private static String orDefault(String text, String byDefault) {
      String value = trimmed(text);
      return value.isEmpty() ? byDefault : value;
   }

   private static String trimmed(String text) {
      return text == null ? "" : text.strip();
   }
}
