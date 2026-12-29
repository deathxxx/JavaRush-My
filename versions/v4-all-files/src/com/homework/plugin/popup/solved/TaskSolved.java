package com.homework.plugin.popup.solved;

import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.component.DialogButton;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.PluginMouseAdapter;
import com.homework.plugin.popup.PopupContent;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.NextTaskNavigator;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.util.Failures;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.util.IconUtil;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class TaskSolved extends PopupContent {
   private final TaskRunResult.TaskValidationResult validationResult;
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   protected static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   public TaskSolved(Task task, TaskRunResult.TaskValidationResult validationResult) {
      this(task, validationResult, true);
   }

   public TaskSolved(Task task, TaskRunResult.TaskValidationResult validationResult, boolean studentIsHere) {
      this.validationResult = validationResult;
      this.setLayout(new BorderLayout(0, 0));
      this.add(new TaskSolved.Header(), "First");
      this.add(new TaskSolved.TaskSolvedContent(), "Center");
      boolean offerNext = studentIsHere && NextTaskNavigator.hasNext(task);
      JPanel south = new JPanel();
      south.setLayout(new BoxLayout(south, 1));
      south.setBackground(PluginColorUtil.TASK_SOLVED_BG_2);
      south.add(new TaskSolved.Footer());
      if (offerNext) {
         south.add(new TaskSolved.Actions(task));
      }

      this.add(south, "Last");
      this.setPreferredSize(new Dimension(500, offerNext ? 643 : 575));
   }

   private class Actions extends JPanel {
      static final int HEIGHT = 68;

      Actions(Task task) {
         super(new FlowLayout(1, 0, 0));
         this.setBackground(PluginColorUtil.TASK_SOLVED_BG_2);
         this.setPreferredSize(new Dimension(500, 68));
         this.setMaximumSize(new Dimension(500, 68));
         this.setBorder(Borders.empty(0, 24, 24, 24));
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         DialogButton nextButton = new DialogButton(localizer.getString("task.solved.next"), true, 452, 44, 20);
         nextButton.onClick(() -> {
            try {
               TaskSolved.this.pluginRegistry.closeActivePopup(null);
               NextTaskNavigator.open(task);
            } catch (Exception failure) {
               Failures.logUnlessCancelled(TaskSolved.LOG, "Cannot open the next task after " + task.getKey(), failure);
            }
         });
         this.add(nextButton);
      }
   }

   private class Footer extends JPanel {
      public Footer() {
         try {
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            this.setBackground(PluginColorUtil.TASK_SOLVED_BG_2);
            JLabel titleLabel = new JLabel(localizer.getString("task.solved.statistics"));
            titleLabel.setFont(Fonts.label().deriveFont(1, 14.0F));
            titleLabel.setForeground(PluginColorUtil.TASK_SOLVED_FONT_2);
            titleLabel.setAlignmentX(0.5F);
            titleLabel.setBorder(Borders.emptyTop(16));
            titleLabel.setBackground(PluginColorUtil.TASK_SOLVED_BG_2);
            JPanel statisticsPanel = new JPanel(new BorderLayout(0, 0));
            statisticsPanel.setBackground(PluginColorUtil.TASK_SOLVED_BG_2);
            JPanel leftSide = new JPanel();
            leftSide.setBackground(PluginColorUtil.TASK_SOLVED_BG_2);
            BoxLayout leftBoxLayout = new BoxLayout(leftSide, 1);
            leftSide.setLayout(leftBoxLayout);
            leftSide.setAlignmentX(0.0F);
            leftSide.setPreferredSize(new Dimension(250, 98));
            JLabel leftSideIcon = new JLabel();
            leftSideIcon.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskSolvedAverageNumber())));
            leftSideIcon.setAlignmentX(0.5F);
            leftSideIcon.setBorder(Borders.emptyBottom(8));
            JLabel leftSideNumber = new JLabel(SolvedStatsFormat.count(TaskSolved.this.validationResult.userSolvedCount));
            leftSideNumber.setFont(Fonts.label().deriveFont(1, 18.0F));
            leftSideNumber.setForeground(PluginColorUtil.TASK_SOLVED_FONT_3);
            leftSideNumber.setAlignmentX(0.5F);
            JLabel leftSideText = new JLabel(localizer.getString("task.solved.count"));
            leftSideText.setFont(Fonts.label().deriveFont(11.0F));
            leftSideText.setAlignmentX(0.5F);
            leftSideText.setForeground(PluginColorUtil.TASK_SOLVED_FONT_4);
            leftSide.add(leftSideIcon);
            leftSide.add(leftSideNumber);
            leftSide.add(leftSideText);
            leftSide.setBorder(Borders.customLine(PluginColorUtil.TASK_SOLVED_BORDER_LINE, 0, 0, 0, 1));
            JPanel rightSide = new JPanel();
            rightSide.setBackground(PluginColorUtil.TASK_SOLVED_BG_2);
            BoxLayout rightBoxLayout = new BoxLayout(rightSide, 1);
            rightSide.setLayout(rightBoxLayout);
            rightSide.setAlignmentX(0.0F);
            rightSide.setPreferredSize(new Dimension(250, 98));
            JLabel rightSideIcon = new JLabel();
            rightSideIcon.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskSolvedAverageNumber())));
            rightSideIcon.setAlignmentX(0.5F);
            rightSideIcon.setBorder(Borders.emptyBottom(8));
            JLabel rightSideNumber = new JLabel(SolvedStatsFormat.average(TaskSolved.this.validationResult.averageAttempts));
            rightSideNumber.setFont(Fonts.label().deriveFont(1, 18.0F));
            rightSideNumber.setForeground(PluginColorUtil.TASK_SOLVED_FONT_3);
            rightSideNumber.setAlignmentX(0.5F);
            JLabel rightSideText = new JLabel(localizer.getString("task.solved.attempts"));
            rightSideText.setFont(Fonts.label().deriveFont(11.0F));
            rightSideText.setAlignmentX(0.5F);
            rightSideText.setForeground(PluginColorUtil.TASK_SOLVED_FONT_4);
            rightSide.add(rightSideIcon);
            rightSide.add(rightSideNumber);
            rightSide.add(rightSideText);
            statisticsPanel.add(leftSide, "West");
            statisticsPanel.add(rightSide, "East");
            statisticsPanel.setPreferredSize(new Dimension(500, 98));
            statisticsPanel.setBorder(Borders.emptyTop(16));
            this.setPreferredSize(new Dimension(500, 166));
            this.add(titleLabel);
            this.add(statisticsPanel);
         } catch (Exception e) {
            TaskSolved.LOG.log(Level.SEVERE, "Error while creating TaskSolved panel Footer", e);
         }
      }
   }

   private class Header extends JPanel {
      public Header() {
         try {
            this.setPreferredSize(new Dimension(500, 63));
            this.setLayout(new BoxLayout(this, 1));
            this.setBackground(PluginColorUtil.TASK_SOLVED_BG_1);
            JPanel closeCrossPanel = new JPanel(new FlowLayout(2, 0, 0));
            closeCrossPanel.setBackground(PluginColorUtil.TASK_SOLVED_BG_1);
            JLabel closeCrossLabel = new JLabel();
            closeCrossLabel.addMouseListener(new PluginMouseAdapter());
            closeCrossLabel.addMouseListener(new MouseAdapter() {
               @Override
               public void mousePressed(MouseEvent e) {
                  TaskSolved.this.pluginRegistry.cancelActivePopup();
               }
            });
            closeCrossLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getTaskSolvedClose()));
            closeCrossLabel.setBorder(Borders.empty(16, 0, 0, 16));
            closeCrossPanel.add(closeCrossLabel);
            closeCrossPanel.setAlignmentX(0.5F);
            closeCrossPanel.setBorder(Borders.empty());
            this.add(closeCrossPanel);
            String title = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task.solved");
            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(Fonts.label().deriveFont(1, 18.0F));
            titleLabel.setForeground(PluginColorUtil.TASK_SOLVED_FONT_2);
            titleLabel.setAlignmentX(0.5F);
            titleLabel.setBorder(Borders.empty());
            this.add(titleLabel);
         } catch (Exception e) {
            TaskSolved.LOG.log(Level.SEVERE, "Error while creating TaskSolved panel Header", e);
         }
      }
   }

   private class TaskSolvedContent extends JPanel {
      public TaskSolvedContent() {
         try {
            this.setBackground(PluginColorUtil.TASK_SOLVED_BG_1);
            JLabel congratulationsLabel = new JLabel();
            congratulationsLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getTaskSolvedProfessor()));
            congratulationsLabel.setAlignmentX(0.5F);
            congratulationsLabel.setBorder(Borders.emptyTop(16));
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            JPanel attemptsPanel = new JPanel(new BorderLayout(0, 0));
            attemptsPanel.setBackground(PluginColorUtil.TASK_SOLVED_BG_1);
            JPanel leftSide = new JPanel();
            leftSide.setBackground(PluginColorUtil.TASK_SOLVED_BG_1);
            BoxLayout leftBoxLayout = new BoxLayout(leftSide, 1);
            leftSide.setLayout(leftBoxLayout);
            leftSide.setAlignmentX(0.0F);
            leftSide.setPreferredSize(new Dimension(156, 90));
            JLabel leftSideIcon = new JLabel();
            leftSideIcon.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskSolvedAttempts())));
            leftSideIcon.setAlignmentX(0.5F);
            leftSideIcon.setBorder(Borders.empty(5, 8, 8, 0));
            JLabel leftSideNumber = new JLabel(SolvedStatsFormat.count(TaskSolved.this.validationResult.yourAttempts));
            leftSideNumber.setFont(Fonts.label().deriveFont(1, 18.0F));
            leftSideNumber.setForeground(PluginColorUtil.TASK_SOLVED_FONT_3);
            leftSideNumber.setAlignmentX(0.5F);
            String yourAttempts = localizer.getString("task.solved.attempts.your");
            JLabel leftSideText = new JLabel(yourAttempts);
            leftSideText.setFont(Fonts.label().deriveFont(11.0F));
            leftSideText.setAlignmentX(0.5F);
            leftSideText.setForeground(PluginColorUtil.TASK_SOLVED_FONT_4);
            leftSide.add(leftSideIcon);
            leftSide.add(leftSideNumber);
            leftSide.add(leftSideText);
            leftSide.setBorder(Borders.customLine(PluginColorUtil.TASK_SOLVED_BORDER_LINE, 0, 0, 0, 1));
            JPanel center = new JPanel();
            center.setBackground(PluginColorUtil.TASK_SOLVED_BG_1);
            BoxLayout centerLayout = new BoxLayout(center, 1);
            center.setLayout(centerLayout);
            center.setAlignmentX(0.0F);
            center.setPreferredSize(new Dimension(156, 90));
            JLabel centerIcon = new JLabel();
            centerIcon.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskSolvedDarkMatter())));
            centerIcon.setAlignmentX(0.5F);
            centerIcon.setBorder(Borders.empty(8, 0));
            int reward = TaskSolved.this.validationResult.rewardDarkMatter == null ? 0 : TaskSolved.this.validationResult.rewardDarkMatter;
            JLabel centerNumber = new JLabel(Integer.toString(reward));
            centerNumber.setFont(Fonts.label().deriveFont(1, 18.0F));
            centerNumber.setForeground(PluginColorUtil.TASK_SOLVED_FONT_3);
            centerNumber.setAlignmentX(0.5F);
            String yourReward = localizer.getString("task.solved.reward");
            JLabel centerText = new JLabel(yourReward);
            centerText.setFont(Fonts.label().deriveFont(11.0F));
            centerText.setAlignmentX(0.5F);
            centerText.setForeground(PluginColorUtil.TASK_SOLVED_FONT_4);
            center.add(centerIcon);
            center.add(centerNumber);
            center.add(centerText);
            center.setBorder(Borders.customLine(PluginColorUtil.TASK_SOLVED_BORDER_LINE, 0, 0, 0, 1));
            JPanel rightSide = new JPanel();
            rightSide.setBackground(PluginColorUtil.TASK_SOLVED_BG_1);
            BoxLayout rightBoxLayout = new BoxLayout(rightSide, 1);
            rightSide.setLayout(rightBoxLayout);
            rightSide.setAlignmentX(0.0F);
            rightSide.setPreferredSize(new Dimension(156, 90));
            JLabel rightSideIcon = new JLabel();
            rightSideIcon.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskSolvedBetterThan())));
            rightSideIcon.setAlignmentX(0.5F);
            JLabel rightSideNumber = new JLabel(SolvedStatsFormat.percent(TaskSolved.this.validationResult.youBetterThen));
            rightSideNumber.setFont(Fonts.label().deriveFont(1, 18.0F));
            rightSideNumber.setForeground(PluginColorUtil.TASK_SOLVED_FONT_3);
            rightSideNumber.setAlignmentX(0.5F);
            String betterThan = localizer.getString("task.solved.better");
            JLabel rightSideText = new JLabel(betterThan);
            rightSideText.setFont(Fonts.label().deriveFont(11.0F));
            rightSideText.setAlignmentX(0.5F);
            rightSideText.setForeground(PluginColorUtil.TASK_SOLVED_FONT_4);
            rightSide.add(rightSideIcon);
            rightSide.add(rightSideNumber);
            rightSide.add(rightSideText);
            attemptsPanel.add(leftSide, "West");
            attemptsPanel.add(center, "Center");
            attemptsPanel.add(rightSide, "East");
            attemptsPanel.setBorder(Borders.empty(16, 16, 24, 16));
            this.add(congratulationsLabel);
            this.add(attemptsPanel);
            this.setPreferredSize(new Dimension(500, 346));
            this.setMaximumSize(new Dimension(500, 346));
         } catch (Exception e) {
            TaskSolved.LOG.log(Level.SEVERE, "Error while creating TaskSolved panel content", e);
         }
      }
   }
}
