package com.homework.plugin.visualtree;

import com.homework.plugin.ui.PluginColorUtil;
import com.intellij.ui.SimpleColoredComponent;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTree;
import javax.swing.border.Border;
import javax.swing.border.MatteBorder;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreeCellRenderer;

public class MyTreeCellRenderer implements TreeCellRenderer {
   private Border emptyBorder = BorderFactory.createEmptyBorder(2, 0, 1, 0);
   private MatteBorder matteBorder = BorderFactory.createMatteBorder(0, 0, 1, 0, PluginColorUtil.TASK_TREE_BG);
   private Border border = BorderFactory.createCompoundBorder(this.matteBorder, this.emptyBorder);

   @Override
   public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded, boolean leaf, int row, boolean hasFocus) {
      if (value instanceof ContainerNode) {
         return new JPanel();
      } else if (value instanceof QuestTreeNode) {
         tree.setRowHeight(0);
         QuestTreeNode node = (QuestTreeNode)value;
         SimpleColoredComponent component = new SimpleColoredComponent();
         component.setIcon(node.getIcon());
         component.append(node.getDisplayText());
         component.setBorder(this.border);
         component.setBackground(PluginColorUtil.TASK_TREE_QUEST_NODE);
         component.setForeground(PluginColorUtil.TASK_TREE_FONT);
         component.setFont(Fonts.label().deriveFont(1, 13.0F));
         return component;
      } else if (value instanceof LevelTreeNode) {
         tree.setRowHeight(0);
         LevelTreeNode node = (LevelTreeNode)value;
         SimpleColoredComponent component = new SimpleColoredComponent();
         component.setIcon(node.getIcon());
         component.append(node.getDisplayText());
         component.setBorder(this.border);
         component.setBackground(PluginColorUtil.TASK_TREE_LEVEL_NODE);
         component.setForeground(PluginColorUtil.TASK_TREE_FONT);
         component.setFont(Fonts.label().deriveFont(13.0F));
         return component;
      } else if (value instanceof EmptyStateNode) {
         tree.setRowHeight(0);
         EmptyStateNode node = (EmptyStateNode)value;
         SimpleColoredComponent component = new SimpleColoredComponent();
         component.append(node.getMessage());
         component.append("   " + node.getHint(), SimpleTextAttributes.GRAYED_ATTRIBUTES);
         component.setBorder(this.border);
         component.setBackground(PluginColorUtil.TASK_TREE_BG);
         component.setForeground(PluginColorUtil.TASK_TREE_FONT);
         component.setFont(Fonts.label().deriveFont(12.0F));
         return component;
      } else if (value instanceof TaskTreeNode) {
         tree.setRowHeight(0);
         TaskTreeNode taskTreeNode = (TaskTreeNode)value;
         return taskTreeNode.getComponent();
      } else {
         return new DefaultTreeCellRenderer().getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
      }
   }
}
