package com.homework.plugin.visualtree;

import com.homework.plugin.client.dto.PremiumRequired;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskStatus;
import com.homework.plugin.task.Teacher;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.util.IconUtil;
import com.intellij.util.ui.ImageUtil;
import com.intellij.util.ui.JBUI;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D.Double;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.LineBorder;
import org.jetbrains.annotations.NotNull;

public class TaskCard extends JPanel {
   private static final Color CARD_BACKGROUND_COLOR = PluginColorUtil.TASK_CARD_BG;
   private static final Color CARD_SELECTED_BACKGROUND_COLOR = PluginColorUtil.TASK_CARD_SELECTED_BG;
   private static final Color HALF_BORDER_COLOR = PluginColorUtil.TASK_CARD_BORDER;
   private static final Color HALF_BORDER_SELECTED_COLOR = PluginColorUtil.TASK_CARD_SELECTED_BORDER;
   private static final Color TREE_BACKGROUND = PluginColorUtil.TASK_TREE_BG;
   private boolean isSelected = false;
   private final TaskDispatcher.TaskStatusListener statusListener;
   private final TaskDispatcher.TaskSelectedListener selectedListener;
   private final TaskDispatcher.TaskDeselectedListener deselectedListener;
   private JPanel leftPanel;
   private Image statusBadge;
   private static final int BADGE_MARGIN = 6;
   private static final int STATUS_BADGE_SIZE = 16;

   public TaskCard(Task task) {
      TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
      Task currentTask = taskDispatcher.getCurrentTask();
      if (currentTask != null) {
         this.isSelected = task.getKey().equals(currentTask.getKey());
      }

      this.setLayout(new BorderLayout());
      this.leftPanel = this.createLeftPanel(task.getTeacher(), task.getTaskStatus(), task.getRating(), task.getPremiumRequired());
      this.statusBadge = PluginImageUtil.getTaskCardStatus(task.getTaskStatus(), task.getPremiumRequired());
      this.statusListener = (changedTask, newTaskStatus) -> {
         if (task.getKey().equals(changedTask.getKey())) {
            this.statusBadge = PluginImageUtil.getTaskCardStatus(newTaskStatus, task.getPremiumRequired());
            this.replaceLeftPanel(this.createLeftPanel(changedTask.getTeacher(), newTaskStatus, changedTask.getRating(), task.getPremiumRequired()));
         }
      };
      taskDispatcher.addTaskStatusListener(this.statusListener);
      JPanel rightPanel = this.createRightPanel(task);
      this.add(this.leftPanel, "West");
      this.add(rightPanel, "Center");
      this.setBorder(new TaskCard.RoundedTaskCardBorder(this.isSelected ? CARD_SELECTED_BACKGROUND_COLOR : CARD_BACKGROUND_COLOR, 16, 8, this.isSelected));
      this.setBackgroundRecursively(this, this.isSelected ? CARD_SELECTED_BACKGROUND_COLOR : CARD_BACKGROUND_COLOR);
      this.selectedListener = task1 -> {
         if (task1 != null) {
            if (task.getKey().equals(task1.getKey())) {
               this.isSelected = true;
               this.setBorder(new TaskCard.RoundedTaskCardBorder(CARD_SELECTED_BACKGROUND_COLOR, 16, 8, true));
               this.setBackgroundRecursively(this, CARD_SELECTED_BACKGROUND_COLOR);
               this.repaint();
            }
         }
      };
      taskDispatcher.addTaskSelectedListener(this.selectedListener);
      this.deselectedListener = task1 -> {
         if (task1 != null) {
            if (task.getKey().equals(task1.getKey())) {
               this.isSelected = false;
               this.setBorder(new TaskCard.RoundedTaskCardBorder(CARD_BACKGROUND_COLOR, 16, 8, false));
               this.setBackgroundRecursively(this, CARD_BACKGROUND_COLOR);
               this.repaint();
            }
         }
      };
      taskDispatcher.addTaskDeselectedListener(this.deselectedListener);
   }

   private void replaceLeftPanel(JPanel fresh) {
      this.remove(this.leftPanel);
      this.leftPanel = fresh;
      this.add(this.leftPanel, "West");
      Color background = this.isSelected ? CARD_SELECTED_BACKGROUND_COLOR : CARD_BACKGROUND_COLOR;
      this.leftPanel.setBackground(background);
      this.setBackgroundRecursively(this.leftPanel, background);
      this.revalidate();
      this.repaint();
   }

   private JPanel createLeftPanel(Teacher teacher, TaskStatus taskStatus, double taskRating, PremiumRequired premiumRequired) {
      JPanel leftPanel = new JPanel(new GridLayout(1, 1)) {
         @Override
         public void setBackground(Color bg) {
            if (bg.equals(TaskCard.CARD_BACKGROUND_COLOR) && !TaskCard.this.isSelected
               || bg.equals(TaskCard.CARD_SELECTED_BACKGROUND_COLOR) && TaskCard.this.isSelected) {
               super.setBackground(bg);
            }
         }
      };
      leftPanel.setOpaque(true);
      leftPanel.add(this.createLeftSidePicture(teacher, taskStatus, taskRating, premiumRequired));
      leftPanel.setPreferredSize(new Dimension(64, 61));
      return leftPanel;
   }

   private JLabel createLeftSidePicture(Teacher teacher, TaskStatus taskStatus, double taskRating, PremiumRequired premiumRequired) {
      JLabel avatarLabel = new JLabel();
      BaseMultiResolutionImage leftSideCardImage = PluginImageUtil.getTaskCardTeacherImageWithStatusAndRating(teacher, taskStatus, taskRating, premiumRequired);
      avatarLabel.setIcon(IconUtil.createImageIcon(leftSideCardImage));
      avatarLabel.setPreferredSize(new Dimension(64, 61));
      return avatarLabel;
   }

   private JPanel createRightPanel(Task task) {
      JPanel rightPanel = new JPanel(new GridLayout(3, 1)) {
         @Override
         public void setBackground(Color bg) {
            if (bg.equals(TaskCard.CARD_BACKGROUND_COLOR) && !TaskCard.this.isSelected
               || bg.equals(TaskCard.CARD_SELECTED_BACKGROUND_COLOR) && TaskCard.this.isSelected) {
               super.setBackground(bg);
            }
         }
      };
      JPanel darkMatterPanel = this.createDarkMatterPanel(task.getReward());
      JPanel titlePanel = this.createTaskTitlePanel(task.getTitle().replaceAll("&lt;", "<"));
      JPanel taskDetailsPanel = this.createTaskDetailsPanel(task.getQuestTitle(), task.getLevel(), task.getLesson());
      rightPanel.add(darkMatterPanel);
      rightPanel.add(titlePanel);
      rightPanel.add(taskDetailsPanel);
      rightPanel.setPreferredSize(new Dimension(188, 61));
      return rightPanel;
   }

   private JPanel createTaskDetailsPanel(String questTitle, int taskLevel, int taskLesson) {
      JPanel taskDetailsPanel = new JPanel(new GridLayout(1, 1)) {
         @Override
         public void setBackground(Color bg) {
            if (bg.equals(TaskCard.CARD_BACKGROUND_COLOR) && !TaskCard.this.isSelected
               || bg.equals(TaskCard.CARD_SELECTED_BACKGROUND_COLOR) && TaskCard.this.isSelected) {
               super.setBackground(bg);
            }
         }
      };
      JLabel taskDetailsLabel = new JLabel();
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      taskDetailsLabel.setText(
         TaskPlace.cardSaysAnything(taskLevel)
            ? String.format(localizer.getString(TaskPlace.cardKey(taskLevel, taskLesson)), TaskPlace.cardArguments(taskLevel, taskLesson))
            : ""
      );
      taskDetailsLabel.setForeground(PluginColorUtil.TASK_CARD_FONT_1);
      taskDetailsLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 22));
      taskDetailsPanel.add(taskDetailsLabel);
      return taskDetailsPanel;
   }

   private JPanel createTaskTitlePanel(String taskTitle) {
      JPanel titlePanel = new JPanel(new GridLayout(1, 1)) {
         @Override
         public void setBackground(Color bg) {
            if (bg.equals(TaskCard.CARD_BACKGROUND_COLOR) && !TaskCard.this.isSelected
               || bg.equals(TaskCard.CARD_SELECTED_BACKGROUND_COLOR) && TaskCard.this.isSelected) {
               super.setBackground(bg);
            }
         }
      };
      JLabel titleLabel = new JLabel();
      titleLabel.setText(taskTitle);
      titleLabel.setForeground(PluginColorUtil.TASK_CARD_FONT_2);
      titleLabel.setFont(titleLabel.getFont().deriveFont(1, 12.0F));
      titlePanel.add(titleLabel);
      return titlePanel;
   }

   private JPanel createDarkMatterPanel(int darkMatterValue) {
      JPanel darkMatterPanel = new JPanel(new FlowLayout(0, 0, 0)) {
         @Override
         public void setBackground(Color bg) {
            if (bg.equals(TaskCard.CARD_BACKGROUND_COLOR) && !TaskCard.this.isSelected
               || bg.equals(TaskCard.CARD_SELECTED_BACKGROUND_COLOR) && TaskCard.this.isSelected) {
               super.setBackground(bg);
            }
         }
      };
      darkMatterPanel.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
      JPanel leftPart = new JPanel(new GridLayout(1, 1, 0, 0)) {
         @Override
         public void setBackground(Color bg) {
            if (bg.equals(TaskCard.CARD_BACKGROUND_COLOR) && !TaskCard.this.isSelected
               || bg.equals(TaskCard.CARD_SELECTED_BACKGROUND_COLOR) && TaskCard.this.isSelected) {
               super.setBackground(bg);
            }
         }
      };
      JLabel leftPartLabel = new JLabel();
      leftPartLabel.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskImgTaskCard())));
      leftPartLabel.setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task"));
      leftPartLabel.setFont(leftPartLabel.getFont().deriveFont(1, 12.0F));
      leftPartLabel.setPreferredSize(
         new Dimension(
            leftPartLabel.getFontMetrics(leftPartLabel.getFont()).stringWidth(leftPartLabel.getText())
               + leftPartLabel.getIcon().getIconWidth()
               + leftPartLabel.getIconTextGap()
               + 4,
            16
         )
      );
      leftPartLabel.setForeground(PluginColorUtil.TASK_CARD_FONT_1);
      leftPart.add(leftPartLabel);
      JPanel rightPart = new JPanel(new GridLayout(1, 1)) {
         @Override
         public void setBackground(Color bg) {
            if (bg.equals(TaskCard.CARD_BACKGROUND_COLOR) && !TaskCard.this.isSelected
               || bg.equals(TaskCard.CARD_SELECTED_BACKGROUND_COLOR) && TaskCard.this.isSelected) {
               super.setBackground(bg);
            }
         }
      };
      JLabel rightPartLabel = new JLabel();
      rightPartLabel.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getDarkMatterTaskCard())));
      rightPartLabel.setText("x" + darkMatterValue);
      rightPartLabel.setFont(rightPartLabel.getFont().deriveFont(1));
      rightPartLabel.setForeground(PluginColorUtil.TASK_CARD_FONT_1);
      rightPart.add(rightPartLabel);
      darkMatterPanel.add(leftPart);
      darkMatterPanel.add(this.createVerticalLine());
      darkMatterPanel.add(rightPart);
      return darkMatterPanel;
   }

   private JLabel createVerticalLine() {
      JLabel label = new JLabel();
      BufferedImage image = ImageUtil.createImage(17, 16, 2);
      Graphics graphics = image.getGraphics();
      graphics.setColor(PluginColorUtil.TASK_CARD_VERTICAL_LINE);
      graphics.drawLine(8, 0, 8, 15);
      graphics.dispose();
      label.setIcon(IconUtil.createImageIcon(image));
      return label;
   }

   private void setBackgroundRecursively(JPanel jPanel, Color color) {
      for (Component child : jPanel.getComponents()) {
         if (child instanceof JPanel) {
            this.setBackgroundRecursively((JPanel)child, color);
         }

         child.setBackground(color);
      }
   }

   @Override
   public void setBackground(Color bg) {
      super.setBackground(TREE_BACKGROUND);
   }

   @Override
   public void paint(Graphics g) {
      super.paint(g);
      if (this.statusBadge != null) {
         int size = this.statusBadge.getWidth(null);
         g.drawImage(this.statusBadge, this.getWidth() - size - JBUI.scale(6), this.getHeight() - this.statusBadge.getHeight(null) - JBUI.scale(6), null);
      }
   }

   private static class RoundedTaskCardBorder extends LineBorder {
      private final int myArcSize;
      private final boolean isSelected;

      public RoundedTaskCardBorder(Color color, int arcSize, int thickness, boolean isSelected) {
         super(color, thickness);
         this.myArcSize = arcSize;
         this.isSelected = isSelected;
      }

      @Override
      public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
         Graphics2D g2 = (Graphics2D)g;
         g2.setColor(this.lineColor);

         for (int i = 0; i < this.thickness; i++) {
            g2.drawRoundRect(x + i, y + i, width - i - i - 1, height - i - i - 1, this.myArcSize, this.myArcSize);
         }

         g2.fillRoundRect(x, y, width - 1, height - 1, this.myArcSize, this.myArcSize);
         g2.setColor(this.isSelected ? TaskCard.HALF_BORDER_SELECTED_COLOR : TaskCard.HALF_BORDER_COLOR);
         Stroke halfWidthStroke = new BasicStroke(0.5F);
         g2.setStroke(halfWidthStroke);
         g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
         Shape shape = new Double(x, y, width - 0.5, height - 0.5, this.myArcSize, this.myArcSize);
         g2.draw(shape);
      }

      public void setColor(@NotNull Color color) {
         this.lineColor = color;
      }
   }
}
