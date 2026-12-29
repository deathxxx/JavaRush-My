package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.util.Failures;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

final class ProjectTrust {
   static final String NEW_API = "com.intellij.ide.trustedProjects.TrustedProjects";
   static final String OLD_API = "com.intellij.ide.impl.TrustedProjects";
   static final List<ProjectTrust.Place> IS_TRUSTED = List.of(
      new ProjectTrust.Place("com.intellij.ide.trustedProjects.TrustedProjects", "isProjectTrusted"),
      new ProjectTrust.Place("com.intellij.ide.impl.TrustedProjects", "isTrusted")
   );
   static final List<ProjectTrust.Place> SET_TRUSTED = List.of(
      new ProjectTrust.Place("com.intellij.ide.trustedProjects.TrustedProjects", "setProjectTrusted"),
      new ProjectTrust.Place("com.intellij.ide.impl.TrustedProjects", "setTrusted")
   );
   private static final AtomicBoolean LOGGED = new AtomicBoolean();

   private ProjectTrust() {
   }

   static ProjectTrust.Access resolve(Function<String, Class<?>> classes, Class<?> projectType) {
      ProjectTrust.Found get = find(classes, IS_TRUSTED, MethodType.methodType(boolean.class, projectType));
      ProjectTrust.Found set = find(classes, SET_TRUSTED, MethodType.methodType(void.class, projectType, boolean.class));
      return new ProjectTrust.Access(get.handle(), set.handle(), "isTrusted " + get.from() + ", setTrusted " + set.from());
   }

   static boolean linksAsTrusted(Boolean trusted, boolean canTrust) {
      return trusted == null || trusted || !canTrust;
   }

   static boolean trustedOrUnknown(Project project) {
      ProjectTrust.Access access = ProjectTrust.Holder.ACCESS;
      if (LOGGED.compareAndSet(false, true)) {
         log().log(Level.INFO, "Java 2026: project trust — " + access.from());
      }

      return linksAsTrusted(ask(access.isTrusted(), project, log()), access.setTrusted() != null);
   }

   static boolean trust(Project project) {
      return set(ProjectTrust.Holder.ACCESS.setTrusted(), project, log());
   }

   static Boolean ask(MethodHandle isTrusted, Object project, Logger log) {
      if (isTrusted == null) {
         return null;
      }

      try {
         return (Boolean)invoke(isTrusted, project, null);
      } catch (RuntimeException e) {
         Failures.logUnlessCancelled(log, "Java 2026: cannot ask whether the project is trusted", e);
         return null;
      }
   }

   static boolean set(MethodHandle setTrusted, Object project, Logger log) {
      if (setTrusted == null) {
         return false;
      }

      try {
         invoke(setTrusted, project, Boolean.TRUE);
         return true;
      } catch (RuntimeException e) {
         Failures.logUnlessCancelled(log, "Java 2026: cannot trust the project", e);
         return false;
      }
   }

   private static Object invoke(MethodHandle handle, Object project, Boolean value) {
      try {
         if (value == null) {
            return (boolean)handle.invoke((Object)project);
         }

         handle.invoke((Object)project, (boolean)value);
         return null;
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }

   private static ProjectTrust.Found find(Function<String, Class<?>> classes, List<ProjectTrust.Place> places, MethodType type) {
      for (ProjectTrust.Place place : places) {
         Class<?> owner = classes.apply(place.className());
         if (owner != null) {
            try {
               return new ProjectTrust.Found(MethodHandles.publicLookup().findStatic(owner, place.name(), type), place.className() + "." + place.name());
            } catch (ReflectiveOperationException | LinkageError var7) {
            }
         }
      }

      return new ProjectTrust.Found(null, "unknown");
   }

   private static Class<?> load(String name) {
      try {
         return Class.forName(name, false, ProjectTrust.class.getClassLoader());
      } catch (ClassNotFoundException | LinkageError e) {
         return null;
      }
   }

   private static Logger log() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }

   record Access(MethodHandle isTrusted, MethodHandle setTrusted, String from) {
   }

   private record Found(MethodHandle handle, String from) {
   }

   private static final class Holder {
      static final ProjectTrust.Access ACCESS = ProjectTrust.resolve(ProjectTrust::load, Project.class);
   }

   record Place(String className, String name) {
   }
}
