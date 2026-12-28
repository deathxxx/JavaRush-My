package com.homework.plugin.northpanel;

import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.intellij.openapi.application.ApplicationManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

final class TaskRootNames {
   private TaskRootNames() {
   }

   static Path folderOf(Task task) {
      return ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(TaskFilesService.class)
         .getTaskFilesRootPath(task);
   }

   static Collection<String> of(Path folder) {
      try (Stream<Path> children = Files.list(folder)) {
         return children.map(child -> child.getFileName().toString()).toList();
      } catch (IOException | RuntimeException failure) {
         return List.of();
      }
   }
}
