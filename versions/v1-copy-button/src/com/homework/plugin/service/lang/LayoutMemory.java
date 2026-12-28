package com.homework.plugin.service.lang;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public final class LayoutMemory {
   private static final Map<Path, LayoutMemory.Laid> BY_FOLDER = new ConcurrentHashMap<>();

   private LayoutMemory() {
   }

   public static void laidOut(Path taskFolder, List<Path> links, List<Path> resources) {
      Path folder = key(taskFolder);
      if (links.isEmpty() && resources.isEmpty()) {
         BY_FOLDER.remove(folder);
      } else {
         BY_FOLDER.put(folder, new LayoutMemory.Laid(keys(links), keys(resources)));
      }
   }

   public static boolean isLink(Path taskFolder, Path file) {
      LayoutMemory.Laid laid = BY_FOLDER.get(key(taskFolder));
      return laid != null && laid.links().contains(key(file));
   }

   public static boolean isResource(Path taskFolder, Path file) {
      LayoutMemory.Laid laid = BY_FOLDER.get(key(taskFolder));
      return laid != null && (laid.resources().contains(key(file)) || laid.links().contains(key(file)));
   }

   private static Set<Path> keys(List<Path> paths) {
      return paths.stream().map(LayoutMemory::key).collect(Collectors.toUnmodifiableSet());
   }

   private static Path key(Path path) {
      return path.toAbsolutePath().normalize();
   }

   private record Laid(Set<Path> links, Set<Path> resources) {
   }
}
