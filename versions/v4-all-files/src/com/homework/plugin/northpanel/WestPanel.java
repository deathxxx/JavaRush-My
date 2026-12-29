package com.homework.plugin.northpanel;

import com.homework.plugin.component.DialogButton;
import com.homework.plugin.popup.PluginPopupFactory;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.util.IconUtil;
import com.intellij.util.ui.JBEmptyBorder;
import com.intellij.util.ui.JBUI.Borders;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Image;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.MatteBorder;

public class WestPanel extends NorthPanelPart {
   public WestPanel(NorthPanelVisualisationMode visualisationMode) {
      this.setLayout(new FlowLayout(0, 0, 0));
      this.visualizationMap.put(NorthPanelVisualisationMode.TASK_SELECTION, new WestPanel.TaskSelectionPanel());
      this.visualizationMap.put(NorthPanelVisualisationMode.TASK_SOLVING, new WestPanel.TaskSolvingPanel());
      this.visualizationMap.put(NorthPanelVisualisationMode.DEBUG, new WestPanel.DebugPanel());
      this.visualizationMap.put(NorthPanelVisualisationMode.PREPARATION, new WestPanel.PreparationPanel());

      for (NorthPanelVisualisationMode northPanelVisualisationMode : this.visualizationMap.keySet()) {
         this.visualizationMap.get(northPanelVisualisationMode).setVisible(visualisationMode == northPanelVisualisationMode);
         this.add(this.visualizationMap.get(northPanelVisualisationMode));
      }
   }

   private static class DebugPanel extends WestPanel.TaskSolvingPanel {
      public DebugPanel() {
      }
   }

   private static class PreparationPanel extends JPanel {
      public PreparationPanel() {
         JLabel jLabel = new JLabel();
         jLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getNorthPanelLogo()));
         jLabel.setText(this.getLabelText());
         jLabel.setFont(this.getFont().deriveFont(1, 14.0F));
         jLabel.setForeground(PluginColorUtil.NORTH_PANEL_FOREGROUND_2);
         jLabel.setBorder(Borders.emptyRight(16));
         String buttonText = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("login.account");
         DialogButton loginButton = new DialogButton(buttonText, false, 177, 44, 20, PluginColorUtil.DIALOG_BUTTON_FONT);
         loginButton.onClick(() -> PluginPopupFactory.getInstance().showLoginPopup());
         this.add(jLabel);
         this.add(loginButton);
         MatteBorder matteBorder = BorderFactory.createMatteBorder(0, 0, 0, 1, PluginColorUtil.NORTH_PANEL_BORDER_1);
         JBEmptyBorder jbEmptyBorder = Borders.empty(5, 17, 5, 0);
         CompoundBorder compoundBorder = BorderFactory.createCompoundBorder(matteBorder, jbEmptyBorder);
         this.setBorder(compoundBorder);
         this.setBackground(PluginColorUtil.NORTH_PANEL_BG_1);
         this.setPreferredSize(new Dimension((int)this.getPreferredSize().getWidth(), 64));
      }

      private String getLabelText() {
         String welcomeSteps = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("welcome.steps");
         return welcomeSteps + ":";
      }
   }

   private static class TaskSelectionPanel extends JLabel {
      public TaskSelectionPanel() {
         this.setIcon(IconUtil.createImageIcon(PluginImageUtil.getNorthPanelLogo()));
         this.setText(this.getLabelText());
         this.setFont(this.getFont().deriveFont(1, 14.0F));
         this.setForeground(PluginColorUtil.NORTH_PANEL_FOREGROUND_2);
         this.setPreferredSize(new Dimension(362, 64));
         MatteBorder matteBorder = BorderFactory.createMatteBorder(0, 0, 0, 1, PluginColorUtil.NORTH_PANEL_BORDER_1);
         JBEmptyBorder jbEmptyBorder = Borders.emptyLeft(17);
         CompoundBorder compoundBorder = BorderFactory.createCompoundBorder(matteBorder, jbEmptyBorder);
         this.setBorder(compoundBorder);
         this.setOpaque(true);
         this.setBackground(PluginColorUtil.NORTH_PANEL_BG_1);
      }

      private String getLabelText() {
         String welcome = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("welcome");
         return welcome
            + " "
            + ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("product.title")
            + "!";
      }
   }

   private static class TaskSolvingPanel extends JPanel {
      private TaskDispatcher.TaskSelectedListener selectedListener;
      private TaskDispatcher.TaskStatusListener statusListener;

      public TaskSolvingPanel() {
         TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
         this.setLayout(new FlowLayout(0, 0, 0));
         JLabel contentLabel = new JLabel();
         Task currentTask = taskDispatcher.getCurrentTask();
         contentLabel.setIcon(
            IconUtil.createImageIcon(
               currentTask == null
                  ? PluginImageUtil.getTaskNorthPanelIcon()
                  : PluginImageUtil.getTaskWithStatusNorthPanelIcon(taskDispatcher.getCurrentTask().getTaskStatus())
            )
         );
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         String noTaskText = localizer.getString("task.not.selected");
         String[] shownTaskKey = new String[]{currentTask == null ? null : currentTask.getKey()};
         contentLabel.setText(currentTask == null ? noTaskText : currentTask.getTitle());
         contentLabel.setFont(this.getFont().deriveFont(1, 14.0F));
         contentLabel.setIconTextGap(10);
         contentLabel.setForeground(PluginColorUtil.NORTH_PANEL_FOREGROUND_2);
         contentLabel.setPreferredSize(new Dimension(362, 64));
         this.selectedListener = task -> {
            shownTaskKey[0] = task == null ? null : task.getKey();
            contentLabel.setIcon(
               IconUtil.createImageIcon(
                  task == null ? PluginImageUtil.getTaskNorthPanelIcon() : PluginImageUtil.getTaskWithStatusNorthPanelIcon(task.getTaskStatus())
               )
            );
            contentLabel.setText(task == null ? noTaskText : task.getTitle());
            this.repaint();
         };
         taskDispatcher.addTaskSelectedListener(this.selectedListener);
         this.statusListener = (changedTask, newStatus) -> {
            String shownKey = shownTaskKey[0];
            if (shownKey != null && changedTask != null && shownKey.equals(changedTask.getKey())) {
               contentLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getTaskWithStatusNorthPanelIcon(newStatus)));
               this.repaint();
            }
         };
         taskDispatcher.addTaskStatusListener(this.statusListener);
         MatteBorder matteBorder = BorderFactory.createMatteBorder(0, 0, 0, 1, PluginColorUtil.NORTH_PANEL_BORDER_2);
         JBEmptyBorder jbEmptyBorder = Borders.emptyLeft(17);
         CompoundBorder compoundBorder = BorderFactory.createCompoundBorder(matteBorder, jbEmptyBorder);
         contentLabel.setBorder(compoundBorder);
         this.add(contentLabel);
         this.setBackground(PluginColorUtil.NORTH_PANEL_BG_2);
         int difficultyLabelOffsetX = 6;
         this.setPreferredSize(
            new Dimension((int)contentLabel.getPreferredSize().getWidth() + difficultyLabelOffsetX, (int)contentLabel.getPreferredSize().getHeight())
         );
      }

      @Override
      public void paint(Graphics g) {
         TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
         super.paint(g);
         if (taskDispatcher.getCurrentTask() != null) {
            Image taskDifficultyImage = PluginImageUtil.getComplexityLabelMultiResolutionImage(taskDispatcher.getCurrentTask().getComplexity());
            int difficultyLabelOffsetY = 6;
            g.drawImage(taskDifficultyImage, (int)this.getPreferredSize().getWidth() - taskDifficultyImage.getWidth(this), difficultyLabelOffsetY, null);
         }
      }
   }
}
