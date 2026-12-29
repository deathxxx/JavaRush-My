package com.homework.plugin.task;

import java.util.List;
import java.util.function.Predicate;

public final class ProjectInterpreter {
   static final String PYTHON_SDK = "Python";

   private ProjectInterpreter() {
   }

   public static String choose(String sdkTypeName, String sdkHome, String projectRoot, ToolLookup.Os os, Predicate<String> isFile) {
      if (sdkTypeName != null && sdkTypeName.startsWith("Python") && sdkHome != null && !sdkHome.isBlank() && isFile.test(sdkHome)) {
         return sdkHome;
      }

      if (projectRoot != null && !projectRoot.isBlank()) {
         for (String candidate : os == ToolLookup.Os.WINDOWS
            ? List.of(ToolLookup.join(os, projectRoot, ".venv", "Scripts", "python.exe"))
            : List.of(ToolLookup.join(os, projectRoot, ".venv", "bin", "python"), ToolLookup.join(os, projectRoot, ".venv", "bin", "python3"))) {
            if (isFile.test(candidate)) {
               return candidate;
            }
         }

         return null;
      } else {
         return null;
      }
   }
}
