package com.homework.plugin.service.lang;

import com.homework.plugin.task.EntryPointChoice;
import com.homework.plugin.task.Java2026Gradle;
import com.intellij.openapi.vfs.VFileProperty;
import com.intellij.openapi.vfs.VirtualFile;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

public final class TaskFolderWalk {
   public static final TaskFolderWalk.Tree<VirtualFile> VFS = new TaskFolderWalk.Tree<VirtualFile>() {
      public List<VirtualFile> children(VirtualFile folder) {
         return folder.isValid() && (!folder.is(VFileProperty.SYMLINK) || !folder.isRecursiveOrCircularSymlink())
            ? Arrays.asList(folder.getChildren())
            : List.of();
      }

      public boolean isFolder(VirtualFile file) {
         return file.isDirectory();
      }

      public String name(VirtualFile file) {
         return file.getName();
      }
   };

   private TaskFolderWalk() {
   }

   public static boolean skips(String normalizedKey, VirtualFile root, VirtualFile file) {
      return root != null
         && file != null
         && file.isDirectory()
         && root.equals(file.getParent())
         && Java2026Gradle.skipsWhenChoosingFiles(normalizedKey, file.getName());
   }

   public static List<VirtualFile> entryFiles(
      String normalizedKey, VirtualFile root, Path rootOnDisk, Predicate<VirtualFile> wanted, Predicate<String> alsoSkipsFolder
   ) {
      return collect(root, VFS, entrySkip(normalizedKey, SolutionFileFilter.profileFor(normalizedKey), rootOnDisk, alsoSkipsFolder), wanted);
   }

   static Predicate<List<String>> entrySkip(String normalizedKey, SolutionFileFilter.Profile profile, Path rootOnDisk, Predicate<String> alsoSkipsFolder) {
      return path -> EntryPointChoice.skipsFolder(normalizedKey, profile, path, signature -> rootOnDisk != null && signature.holds(onDisk(rootOnDisk, path)))
         || alsoSkipsFolder.test(path.get(path.size() - 1));
   }

   public static <F> List<F> collect(F root, TaskFolderWalk.Tree<F> tree, Predicate<List<String>> skipsFolder, Predicate<F> wanted) {
      List<F> found = new ArrayList<>();
      if (root != null) {
         collect(root, new ArrayList<>(), tree, skipsFolder, wanted, found);
      }

      return found;
   }

   private static <F> void collect(
      F folder, List<String> path, TaskFolderWalk.Tree<F> tree, Predicate<List<String>> skipsFolder, Predicate<F> wanted, List<F> found
   ) {
      for (F child : tree.children(folder)) {
         if (tree.isFolder(child)) {
            path.add(tree.name(child));
            if (!skipsFolder.test(List.copyOf(path))) {
               collect(child, path, tree, skipsFolder, wanted, found);
            }

            path.remove(path.size() - 1);
         } else if (wanted.test(child)) {
            found.add(child);
         }
      }
   }

   private static Path onDisk(Path root, List<String> path) {
      Path dir = root;

      for (String segment : path) {
         dir = dir.resolve(segment);
      }

      return dir;
   }

   public interface Tree<F> {
      List<F> children(F var1);

      boolean isFolder(F var1);

      String name(F var1);
   }
}
