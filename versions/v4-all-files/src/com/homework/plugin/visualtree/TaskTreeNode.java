package com.homework.plugin.visualtree;

import com.homework.plugin.task.Task;
import com.intellij.openapi.project.Project;
import com.intellij.packageDependencies.ui.PackageDependenciesNode;
import java.util.function.Function;
import javax.swing.JPanel;
import org.jetbrains.annotations.NotNull;

public class TaskTreeNode extends PackageDependenciesNode implements Invisible {
   private final Function<Task, JPanel> cardSource;
   private Task task;
   private JPanel component;
   private boolean isVisible;

   public TaskTreeNode(@NotNull Project project, Task task) {
      this(project, task, null);
   }

   public TaskTreeNode(@NotNull Project project, Task task, Function<Task, JPanel> cardSource) {
      super(project);
      this.task = task;
      this.cardSource = cardSource;
   }

   public Task getTask() {
      return this.task;
   }

   public void setTask(Task task) {
      this.task = task;
   }

   public JPanel getComponent() {
      if (this.component == null) {
         this.component = this.cardSource == null ? new TaskCardBuilder().getTaskCard(this.task) : this.cardSource.apply(this.task);
      }

      return this.component;
   }

   @Override
   public boolean isVisible() {
      return this.isVisible;
   }

   @Override
   public void setIsVisible(boolean isVisible) {
      this.isVisible = isVisible;
   }
}
