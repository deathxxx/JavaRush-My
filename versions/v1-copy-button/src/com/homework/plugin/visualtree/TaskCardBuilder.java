package com.homework.plugin.visualtree;

import com.homework.plugin.task.Complexity;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.JBUI.Borders;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.LayoutManager;
import javax.swing.JPanel;

public class TaskCardBuilder {
   private static final int CARD_BODY_WIDTH = 268;
   private static final int DIFFICULTY_BADGE_OVERHANG = 6;
   private static final int CARD_VERTICAL_INSET = 8;
   private static final int CARD_WIDTH = 274;
   private static final int CARD_HEIGHT = 97;

   public JPanel getTaskCard(Task task) {
      Dimension containerSize = new Dimension(268, CARD_HEIGHT);
      TaskCardBuilder.TaskCardDifficultyLabel container = new TaskCardBuilder.TaskCardDifficultyLabel(task.getComplexity(), new BorderLayout());
      TaskCard cardPanel = new TaskCard(task);
      container.add(cardPanel, "Center");
      container.setPreferredSize(containerSize);
      container.setBorder(Borders.empty(8, 0, 8, 6));
      container.setBackground(PluginColorUtil.TASK_TREE_BG);
      return container;
   }

   public static int getCardWidth() {
      return CARD_WIDTH;
   }

   public static int getCardBodyWidth() {
      return 268;
   }

   public static int getCardVerticalInset() {
      return JBUI.scale(8);
   }

   public static int getCardHeight() {
      return CARD_HEIGHT;
   }

   private static class TaskCardDifficultyLabel extends JPanel {
      private final Complexity complexity;

      public TaskCardDifficultyLabel(Complexity complexity, LayoutManager layoutManager) {
         super(layoutManager);
         this.complexity = complexity;
      }

      @Override
      public void paint(Graphics g) {
         super.paint(g);
         Image taskDifficultyImage = PluginImageUtil.getComplexityLabelMultiResolutionImage(this.complexity);
         int offsetY = (int)Math.round(taskDifficultyImage.getHeight(null) / 3.0);
         int offsetX = (int)Math.round(taskDifficultyImage.getHeight(null) / 4.0);
         int bodyRight = this.getWidth() - 6;
         g.drawImage(taskDifficultyImage, bodyRight - taskDifficultyImage.getWidth(null) + offsetX, this.getBorder().getBorderInsets(this).top + offsetY, null);
      }

      @Override
      public void setBackground(Color bg) {
         super.setBackground(PluginColorUtil.TASK_TREE_BG);
      }
   }
}
