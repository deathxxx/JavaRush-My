package com.homework.plugin.service;

import com.homework.plugin.task.PhpErrorLinks;
import com.intellij.execution.filters.Filter;
import com.intellij.execution.filters.LazyFileHyperlinkInfo;
import com.intellij.execution.filters.Filter.Result;
import com.intellij.execution.filters.Filter.ResultItem;
import com.intellij.openapi.project.Project;
import java.util.ArrayList;
import java.util.List;

final class PhpOutputFilter implements Filter {
   private final Project project;

   PhpOutputFilter(Project project) {
      this.project = project;
   }

   public Result applyFilter(String line, int entireLength) {
      List<PhpErrorLinks.Link> links = PhpErrorLinks.find(line);
      if (links.isEmpty()) {
         return null;
      }

      int offset = entireLength - line.length();
      List<ResultItem> items = new ArrayList<>();

      for (PhpErrorLinks.Link link : links) {
         items.add(new ResultItem(offset + link.start(), offset + link.end(), new LazyFileHyperlinkInfo(this.project, link.path(), link.line() - 1, 0)));
      }

      return new Result(items);
   }
}
