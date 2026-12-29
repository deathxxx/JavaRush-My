package com.homework.plugin.service;

import com.homework.plugin.task.Java2026Jackson;
import com.intellij.jarRepository.JarRepositoryManager;
import com.intellij.jarRepository.RepositoryLibraryType;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.LibraryOrderEntry;
import com.intellij.openapi.roots.ModifiableRootModel;
import com.intellij.openapi.roots.ModuleRootManager;
import com.intellij.openapi.roots.ModuleRootModel;
import com.intellij.openapi.roots.OrderEntry;
import com.intellij.openapi.roots.OrderRootType;
import com.intellij.openapi.roots.impl.libraries.LibraryEx;
import com.intellij.openapi.roots.impl.libraries.LibraryEx.ModifiableModelEx;
import com.intellij.openapi.roots.libraries.Library;
import com.intellij.openapi.roots.libraries.LibraryTable;
import com.intellij.openapi.roots.libraries.LibraryTablesRegistrar;
import com.intellij.openapi.roots.libraries.PersistentLibraryKind;
import com.intellij.openapi.roots.libraries.LibraryTable.ModifiableModel;
import com.intellij.openapi.roots.libraries.ui.OrderRoot;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.vfs.VirtualFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.jetbrains.concurrency.Promise;
import org.jetbrains.idea.maven.utils.library.RepositoryLibraryProperties;

final class Java2026JacksonLibrary {
   private Java2026JacksonLibrary() {
   }

   static Java2026JacksonLibrary.Facts facts(Project project, Module course) {
      Library library = projectLibraries(project).getLibraryByName("jackson-3");
      return new Java2026JacksonLibrary.Facts(stateOf(project, library), dependsOn(ModuleRootManager.getInstance(course)), library);
   }

   static void download(Project project, Consumer<List<VirtualFile>> done, Consumer<Throwable> failed) {
      Path copyTo;
      try {
         copyTo = libraryDir(project);
         Files.createDirectories(copyTo);
      } catch (IOException | InvalidPathException e) {
         failed.accept(e);
         return;
      }

      Promise<List<OrderRoot>> roots = JarRepositoryManager.loadDependenciesAsync(project, properties(), false, false, null, copyTo.toString());
      roots.onError(failed);
      roots.onSuccess(found -> done.accept(classesRoots(found)));
   }

   private static Path libraryDir(Project project) throws IOException {
      String base = project.getBasePath();
      if (base == null) {
         throw new IOException("the project has no base path");
      } else {
         return Path.of(base, "libraries/jackson-3");
      }
   }

   private static List<VirtualFile> classesRoots(List<OrderRoot> roots) {
      List<VirtualFile> classes = new ArrayList<>();
      if (roots != null) {
         for (OrderRoot root : roots) {
            if (root.getType() == OrderRootType.CLASSES) {
               classes.add(root.getFile());
            }
         }
      }

      return classes;
   }

   static boolean write(Project project, List<VirtualFile> classes) {
      LibraryTable table = projectLibraries(project);
      Library existing = table.getLibraryByName("jackson-3");
      Java2026Jackson.Library state = stateOf(project, existing);
      if (state == Java2026Jackson.Library.FOREIGN) {
         return false;
      }

      if (state == Java2026Jackson.Library.READY) {
         return true;
      }

      ModifiableModel tableModel = existing == null ? table.getModifiableModel() : null;
      ModifiableModelEx model = null;
      boolean libraryCommitted = false;
      boolean tableCommitted = tableModel == null;

      try {
         Library library = existing != null ? existing : tableModel.createLibrary("jackson-3");
         model = ((LibraryEx)library).getModifiableModel();
         model.setKind(null);

         for (String url : model.getUrls(OrderRootType.CLASSES)) {
            model.removeRoot(url, OrderRootType.CLASSES);
         }

         for (VirtualFile root : classes) {
            model.addRoot(root, OrderRootType.CLASSES);
         }

         model.commit();
         libraryCommitted = true;
         if (tableModel != null) {
            tableModel.commit();
            tableCommitted = true;
         }
      } finally {
         if (!libraryCommitted && model != null) {
            Disposer.dispose(model);
         }

         if (!tableCommitted) {
            Disposer.dispose(tableModel);
         }
      }

      return true;
   }

   static boolean depend(ModifiableRootModel root, Project project) {
      Java2026JacksonLibrary.Facts now = (Java2026JacksonLibrary.Facts)ApplicationManager.getApplication().runReadAction(() -> {
         if (project.isDisposed()) {
            return Java2026JacksonLibrary.Facts.NONE;
         }

         Library library = projectLibraries(project).getLibraryByName("jackson-3");
         return new Java2026JacksonLibrary.Facts(stateOf(project, library), false, library);
      });
      if (Java2026Jackson.addsDependency(now.state(), dependsOn(root))) {
         root.addLibraryEntry(now.library());
         return true;
      } else {
         return false;
      }
   }

   static boolean dependsOn(ModuleRootModel model) {
      for (OrderEntry entry : model.getOrderEntries()) {
         if (entry instanceof LibraryOrderEntry library && Java2026Jackson.isOurDependency(library.getLibraryLevel(), library.getLibraryName())) {
            return true;
         }
      }

      return false;
   }

   private static Java2026Jackson.Library stateOf(Project project, Library library) {
      if (library == null) {
         return Java2026Jackson.library(false, null, null, List.of(), 0, project.getBasePath());
      }

      PersistentLibraryKind<?> kind = library instanceof LibraryEx ex ? ex.getKind() : null;
      String mavenId = library instanceof LibraryEx ex
            && RepositoryLibraryType.REPOSITORY_LIBRARY_KIND.equals(kind)
            && ex.getProperties() instanceof RepositoryLibraryProperties maven
         ? maven.getMavenId()
         : null;
      return Java2026Jackson.library(
         true,
         kind == null ? null : kind.getKindId(),
         mavenId,
         List.of(library.getUrls(OrderRootType.CLASSES)),
         library.getFiles(OrderRootType.CLASSES).length,
         project.getBasePath()
      );
   }

   private static RepositoryLibraryProperties properties() {
      return new RepositoryLibraryProperties("tools.jackson.core", "jackson-databind", "3.1.8");
   }

   private static LibraryTable projectLibraries(Project project) {
      return LibraryTablesRegistrar.getInstance().getLibraryTable(project);
   }

   record Facts(Java2026Jackson.Library state, boolean dependency, Library library) {
      static final Java2026JacksonLibrary.Facts NONE = new Java2026JacksonLibrary.Facts(Java2026Jackson.Library.ABSENT, false, null);
   }
}
