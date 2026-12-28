package com.homework.plugin.visualtree;

import com.homework.plugin.task.NodeIdentity;
import com.homework.plugin.task.Quest;
import com.homework.plugin.ui.PluginImageUtil;
import com.intellij.openapi.project.Project;
import com.intellij.packageDependencies.ui.PackageDependenciesNode;
import java.util.Objects;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import org.jetbrains.annotations.NotNull;

public class QuestTreeNode extends PackageDependenciesNode implements Invisible, MyTreeMarker {
   private Quest quest;
   private boolean isVisible = true;
   private final Icon icon = new ImageIcon(PluginImageUtil.getTreeViewDirectory());
   private String displayText;

   public QuestTreeNode(@NotNull Project project, Quest quest) {
      super(project);
      this.quest = quest;
      this.setUserObject(quest.getTitle());
   }

   public Icon getIcon() {
      return this.icon;
   }

   public Quest getQuest() {
      return this.quest;
   }

   public void setQuest(Quest quest) {
      this.quest = quest;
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
         QuestTreeNode that = (QuestTreeNode)o;
         return Objects.equals(NodeIdentity.ofQuest(this.quest), NodeIdentity.ofQuest(that.quest));
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(NodeIdentity.ofQuest(this.quest));
   }

   public void setModuleProgress(int done, int total) {
      this.displayText = LevelNodeLabel.withProgress(this.toString(), done, total);
   }

   public String getDisplayText() {
      return this.displayText == null ? this.toString() : this.displayText;
   }
}
