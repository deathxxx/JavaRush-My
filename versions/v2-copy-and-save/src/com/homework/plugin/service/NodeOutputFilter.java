package com.homework.plugin.service;

import com.homework.plugin.task.NodeErrorLinks;
import com.intellij.execution.filters.Filter;
import com.intellij.execution.filters.LazyFileHyperlinkInfo;
import com.intellij.execution.filters.Filter.Result;
import com.intellij.execution.filters.Filter.ResultItem;
import com.intellij.openapi.project.Project;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

final class NodeOutputFilter implements Filter {
   private final Project project;
   private final Path workDir;

   NodeOutputFilter(Project project, Path workDir) {
      this.project = project;
      this.workDir = workDir;
   }

   public Result applyFilter(String line, int entireLength) {
      List<NodeErrorLinks.Link> links = NodeErrorLinks.find(line);
      if (links.isEmpty()) {
         return null;
      }

      int offset = entireLength - line.length();
      List<ResultItem> items = new ArrayList<>();

      for (NodeErrorLinks.Link link : links) {
         String path = this.absolute(link.path());
         if (path != null) {
            items.add(
               new ResultItem(offset + link.start(), offset + link.end(), new LazyFileHyperlinkInfo(this.project, path, link.line() - 1, link.column() - 1))
            );
         }
      }

      return items.isEmpty() ? null : new Result(items);
   }

   private String absolute(String path) {
      try {
         Path file = Path.of(path);
         return (!file.isAbsolute() && this.workDir != null ? this.workDir.resolve(file) : file).normalize().toString();
      } catch (InvalidPathException broken) {
         return null;
      }
   }
}
