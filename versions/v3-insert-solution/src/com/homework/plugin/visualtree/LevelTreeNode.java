package com.homework.plugin.visualtree;

import com.homework.plugin.task.Level;
import com.homework.plugin.task.NodeIdentity;
import com.homework.plugin.task.TreeNodeVisibility;
import com.homework.plugin.ui.PluginImageUtil;
import com.intellij.openapi.project.Project;
import com.intellij.packageDependencies.ui.PackageDependenciesNode;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import org.jetbrains.annotations.NotNull;

public class LevelTreeNode extends PackageDependenciesNode implements Invisible, MyTreeMarker {
   private Level taskLevel;
   private LevelNodeLabel.State loadState = LevelNodeLabel.State.NONE;
   private String displayText;
   private int solvedTasks;
   private int totalTasks;
   private boolean locked;
   private String stateText;
   private boolean isVisible = true;
   private final Icon icon = new ImageIcon(PluginImageUtil.getTreeViewDirectory());

   public LevelTreeNode(@NotNull Project project, Level taskLevel) {
      super(project);
      this.taskLevel = taskLevel;
      this.setUserObject(LevelNodeLabel.baseTitle(taskLevel.getIdentifier(), taskLevel.getTitle()));
   }

   public void setLoadState(LevelNodeLabel.State state, String stateText) {
      this.loadState = state == null ? LevelNodeLabel.State.NONE : state;
      this.stateText = stateText;
      this.rebuildDisplayText();
   }

   public void setProgress(int solved, int total) {
      this.solvedTasks = solved;
      this.totalTasks = total;
      this.rebuildDisplayText();
   }

   private void rebuildDisplayText() {
      String base = LevelNodeLabel.withLock(
         LevelNodeLabel.withProgress(LevelNodeLabel.baseTitle(this.taskLevel.getIdentifier(), this.taskLevel.getTitle()), this.solvedTasks, this.totalTasks),
         this.locked
      );
      this.displayText = LevelNodeLabel.text(base, this.loadState, this.stateText);
   }

   public void setLocked(boolean locked) {
      this.locked = locked;
      this.rebuildDisplayText();
   }

   public String getDisplayText() {
      return this.displayText == null ? String.valueOf(this.getUserObject()) : this.displayText;
   }

   public LevelNodeLabel.State getLoadState() {
      return this.loadState;
   }

   public Icon getIcon() {
      return this.icon;
   }

   public boolean isLeaf() {
      return !TreeNodeVisibility.tasksLoaded(this.taskLevel) ? false : super.isLeaf();
   }

   public boolean getAllowsChildren() {
      return true;
   }

   public Level getTaskLevel() {
      return this.taskLevel;
   }

   public void setTaskLevel(Level taskLevel) {
      this.taskLevel = taskLevel;
   }

   @Override
   public boolean isVisible() {
      return this.isVisible;
   }

   @Override
   public void setIsVisible(boolean isVisible) {
      this.isVisible = isVisible;
   }

   @Override
   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         LevelTreeNode that = (LevelTreeNode)o;
         return NodeIdentity.sameLevel(this.taskLevel, that.taskLevel);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      return NodeIdentity.levelHash(this.taskLevel);
   }
}
