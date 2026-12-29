package com.homework.plugin.service;

import com.homework.plugin.client.dto.user.ProfessionName;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.popup.settings.SqlConfigurable;
import com.homework.plugin.task.SqlRun;
import com.homework.plugin.task.SqlServers;
import com.homework.plugin.task.TaskProfile;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.task.TaskProfiles;
import com.homework.plugin.task.ToolLookup;
import com.homework.plugin.util.Failures;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.project.Project;

public final class SqlSettings {
   private static final String KEY = "com.homework.plugin.sql.";
   private static volatile boolean shown;

   private SqlSettings() {
   }

   public static SqlServers read() {
      PropertiesComponent stored = PropertiesComponent.getInstance();
      String psql = stored.getValue("com.homework.plugin.sql.psql");
      return new SqlServers(address(stored, "own", SqlRun.OWN), address(stored, "vector", SqlRun.VECTOR), psql == null ? "" : psql);
   }

   public static void write(SqlServers servers) {
      PropertiesComponent stored = PropertiesComponent.getInstance();
      keep(stored, "own", servers.own(), SqlRun.OWN);
      keep(stored, "vector", servers.vector(), SqlRun.VECTOR);
      stored.setValue("com.homework.plugin.sql.psql", servers.psql(), "");
   }

   private static SqlRun.Address address(PropertiesComponent stored, String server, SqlRun.Address byDefault) {
      String prefix = "com.homework.plugin.sql." + server + ".";
      return SqlServers.stored(stored.getValue(prefix + "host"), stored.getValue(prefix + "port"), stored.getValue(prefix + "user"), byDefault);
   }

   private static void keep(PropertiesComponent stored, String server, SqlRun.Address address, SqlRun.Address byDefault) {
      String prefix = "com.homework.plugin.sql." + server + ".";
      stored.setValue(prefix + "host", address.host(), byDefault.host());
      stored.setValue(prefix + "port", String.valueOf(address.port()), String.valueOf(byDefault.port()));
      stored.setValue(prefix + "user", address.user(), byDefault.user());
   }

   public static String program(String tool, ToolLookup.Machine machine) {
      return read().program(tool, machine.os(), machine.isFile());
   }

   public static boolean findsPsql(String path) {
      ToolLookup.Os os = CourseCommandRunner.os();
      return SqlServers.psqlFile(path, os, file -> CourseCommandRunner.isExecutable(file, os)) != null;
   }

   static boolean needed(TaskProfile course, TaskProfile task, SqlServers servers) {
      return psql(course) || psql(task) || !SqlServers.DEFAULT.equals(servers);
   }

   private static boolean psql(TaskProfile row) {
      return row != null && row.run() != null && row.run().kind() == TaskProfile.RunKind.PSQL;
   }

   public static boolean needed() {
      if (!shown) {
         try {
            String course = ProfessionName.of(CourseToolsNotice.settings().getMeProfile());
            shown = needed(
               TaskProfiles.forCourse(TaskProfileRows.TABLE, course, TaskProfiles.Switches.read()),
               TaskProfileRows.forKey(CourseToolsNotice.currentTaskKey()),
               read()
            );
         } catch (RuntimeException failure) {
            Failures.logUnlessCancelled(
               ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger(),
               "Cannot tell whether the PostgreSQL settings are needed",
               failure
            );
         }
      }

      return shown;
   }

   public static void open(Project project) {
      ShowSettingsUtil.getInstance().editConfigurable(project != null && project.isDisposed() ? null : project, new SqlConfigurable(), (Runnable)null);
   }
}
