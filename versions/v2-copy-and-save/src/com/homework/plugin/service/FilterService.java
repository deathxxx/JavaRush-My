package com.homework.plugin.service;

import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskSearch;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.visualtree.LevelTreeNode;
import com.homework.plugin.visualtree.QuestTreeNode;
import com.homework.plugin.visualtree.TaskTreeNode;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeNode;

public final class FilterService {
   private final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   private List<TaskTree.Filter> activeFilters;
   private Predicate<Task> filterPredicate;
   private String searchQuery = "";
   private String preparedSearch = TaskSearch.prepare("");

   public FilterService() {
      this.activeFilters = this.settings.getTaskFilters();
      if (Objects.isNull(this.activeFilters) || this.activeFilters.size() == 0) {
         this.activeFilters = new ArrayList<>();
         this.activeFilters.add(TaskTree.Filter.ALL);
      }

      this.filterPredicate = TaskTree.Filter.getPredicateForFilters(this.activeFilters);
   }

   public List<TaskTree.Filter> getActiveFilters() {
      return this.activeFilters;
   }

   public void setActiveFilters(List<TaskTree.Filter> activeFilters) {
      this.activeFilters = activeFilters;
   }

   public void addFilter(TaskTree.Filter filter) {
      this.activeFilters.add(filter);
   }

   public void addFilters(List<TaskTree.Filter> filters) {
      this.activeFilters.addAll(filters);
   }

   public void removeFilter(TaskTree.Filter filter) {
      this.activeFilters.remove(filter);
   }

   public void removeFilters(List<TaskTree.Filter> filters) {
      this.activeFilters.removeAll(filters);
   }

   public void removeAll() {
      this.activeFilters.clear();
   }

   public boolean contains(TaskTree.Filter filter) {
      return this.activeFilters.contains(filter);
   }

   public boolean isTaskSuitFilter(Task task) {
      return this.filterPredicate.test(task) && TaskSearch.matchesPrepared(task.getTitle(), task.getKey(), this.preparedSearch);
   }

   public String getSearchQuery() {
      return this.searchQuery;
   }

   public boolean setSearchQuery(String query) {
      String updated = query == null ? "" : query;
      if (updated.equals(this.searchQuery)) {
         return false;
      }

      this.searchQuery = updated;
      this.preparedSearch = TaskSearch.prepare(updated);
      this.repaintService.notifyTaskFiltersApplied();
      return true;
   }

   public void commit() {
      this.settings.setTaskFilters(this.activeFilters);
      this.filterPredicate = TaskTree.Filter.getPredicateForFilters(this.activeFilters);
      this.repaintService.notifyTaskFiltersApplied();
   }

   public void applyFiltersToRootNode(DefaultMutableTreeNode rootNode) {
      Enumeration<TreeNode> questNodes = rootNode.children();
      Iterator<TreeNode> questNodesIterator = questNodes.asIterator();

      while (questNodesIterator.hasNext()) {
         TreeNode next = questNodesIterator.next();
         if (next instanceof QuestTreeNode questNode) {
            boolean isQuestNodeVisible = false;
            Iterator<TreeNode> levelNodesIterator = questNode.children().asIterator();

            while (levelNodesIterator.hasNext()) {
               if (levelNodesIterator.next() instanceof LevelTreeNode levelNode) {
                  boolean isLevelNodeVisible = false;
                  Iterator<TreeNode> taskNodesIterator = levelNode.children().asIterator();

                  while (taskNodesIterator.hasNext()) {
                     if (taskNodesIterator.next() instanceof TaskTreeNode taskNode) {
                        boolean isTaskVisible = this.isTaskSuitFilter(taskNode.getTask());
                        taskNode.setIsVisible(isTaskVisible);
                        if (isTaskVisible) {
                           isLevelNodeVisible = true;
                        }
                     }
                  }

                  levelNode.setIsVisible(isLevelNodeVisible);
                  if (isLevelNodeVisible) {
                     isQuestNodeVisible = true;
                  }
               }
            }

            questNode.setIsVisible(isQuestNodeVisible);
         }
      }
   }
}
