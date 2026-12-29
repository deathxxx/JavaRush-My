package com.homework.plugin.service;

import java.util.List;

public final class LanguageImplementationPick {
   private LanguageImplementationPick() {
   }

   public static String prefixFor(PluginPlatform platform) {
      if (platform == null) {
         return "Java";
      }

      return switch (platform) {
         case PYCHARM -> "Python";
         case WEB_STORM -> "Web";
         case RIDER -> "CSharp";
         case CLION -> "Cpp";
         case GOLAND -> "Go";
         default -> "Java";
      };
   }

   public static <T> T pick(List<T> implementations, PluginPlatform platform) {
      if (implementations != null && !implementations.isEmpty()) {
         if (implementations.size() == 1) {
            return implementations.get(0);
         }

         String prefix = prefixFor(platform);

         for (T implementation : implementations) {
            if (implementation != null && implementation.getClass().getSimpleName().startsWith(prefix)) {
               return implementation;
            }
         }

         return null;
      } else {
         return null;
      }
   }
}
