package com.homework.plugin.task;

import com.homework.plugin.service.lang.SolutionFileFilter;
import com.homework.plugin.service.lang.SubmitSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

public final class EntryPointChoice {
   private static final Set<String> PYTHON_ENVIRONMENTS = Set.of(".venv", "venv", "env", "site-packages");

   private EntryPointChoice() {
   }

   public static String choose(List<String> fileNames) {
      return choose(fileNames, name -> false);
   }

   public static String choose(List<String> fileNames, Predicate<String> opensOutsideEditor) {
      if (fileNames != null && !fileNames.isEmpty()) {
         for (String name : fileNames) {
            if (name != null && name.toLowerCase().startsWith("solution") && opensInEditor(name, opensOutsideEditor)) {
               return name;
            }
         }

         for (String name : fileNames) {
            if (name != null && !name.isBlank() && opensInEditor(name, opensOutsideEditor)) {
               return name;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static boolean opensInEditor(String name, Predicate<String> opensOutsideEditor) {
      return !SystemAppFiles.isSystemAppFile(name) && !opensOutsideEditor.test(name);
   }

   public static List<String> onSelect(List<String> named, Collection<String> rootFiles) {
      List<String> chosen = new ArrayList<>();

      for (String name : named) {
         if (rootFiles.contains(name) && !chosen.contains(name)) {
            chosen.add(name);
         }
      }

      return chosen;
   }

   public static boolean skipsFolder(String folderName, SolutionFileFilter.Profile profile) {
      return "build".equals(folderName)
         || ".gradle".equals(folderName)
         || isPythonEnvironment(folderName)
         || SolutionFileFilter.closesDirectory(profile, folderName)
         || profile == SolutionFileFilter.Profile.PHP_2026 && folderName != null && folderName.startsWith(".");
   }

   public static boolean isPythonEnvironment(String folderName) {
      return folderName != null && PYTHON_ENVIRONMENTS.contains(folderName.toLowerCase(Locale.ROOT));
   }

   public static boolean skipsFolder(String normalizedKey, SolutionFileFilter.Profile profile, List<String> path, Predicate<SubmitSet.Signature> signature) {
      if (path != null && !path.isEmpty()) {
         String name = path.get(path.size() - 1);
         if (!skipsFolder(name, profile) && (path.size() != 1 || !Java2026Gradle.skipsWhenChoosingFiles(normalizedKey, name))) {
            String[] lowered = new String[path.size()];

            for (int i = 0; i < lowered.length; i++) {
               lowered[i] = path.get(i).toLowerCase(Locale.ROOT);
            }

            return SolutionFileFilter.hidesEntryPoint(profile, lowered, signature);
         } else {
            return true;
         }
      } else {
         return false;
      }
   }
}
