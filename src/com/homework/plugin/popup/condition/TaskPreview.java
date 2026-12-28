package com.homework.plugin.popup.condition;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.TaskConditionInfo;
import com.homework.plugin.component.DialogButton;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.popup.LoadingPanel;
import com.homework.plugin.popup.PopupContent;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.util.SafeCallback;
import com.homework.plugin.visualtree.TaskPlace;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.util.IconUtil;
import com.intellij.util.ui.ImageUtil;
import com.intellij.util.ui.JBImageIcon;
import com.intellij.util.ui.JBUI.Borders;
import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class TaskPreview extends PopupContent {
   private final Task task;
   private final TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   public TaskPreview(Task task) {
      this.task = task;
      this.setPreferredSize(new Dimension(550, 591));
      this.setLayout(new BorderLayout(0, 0));
      this.add(new TaskPreview.Header(), "First");
      this.add(new TaskPreview.TaskPreviewContent(), "Center");
      this.add(new TaskPreview.Footer(), "Last");
   }

   private class Footer extends JPanel {
      public Footer() {
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         this.setLayout(new FlowLayout(0, 16, 16));
         this.setPreferredSize(new Dimension(550, 84));
         DialogButton cancelButton = new DialogButton(localizer.getString("button.cancel"), false, 243, 44, 20);
         cancelButton.onClick(TaskPreview.this.pluginRegistry::cancelActivePopup);
         this.add(cancelButton);
         DialogButton openButton = new DialogButton(localizer.getString("button.open"), true, 243, 44, 20);
         openButton.onClick(() -> {
            TaskPreview.this.LOG.log(Level.INFO, "Open pressed");

            try {
               TaskPreview.this.pluginRegistry.closeActivePopup(null);
               TaskPreview.this.LOG.log(Level.INFO, "PopUpClosed");
               TaskPreview.this.taskDispatcher.taskSelected(TaskPreview.this.task);
               TaskPreview.this.LOG.log(Level.INFO, "Task selected");
            } catch (Throwable t) {
               TaskPreview.this.LOG.log(Level.SEVERE, "ERROR during button usage : " + t.getMessage(), t);
            }
         });
         this.add(openButton);
         this.setBorder(Borders.empty(0, 8, 8, 8));
         this.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
      }
   }

   private class Header extends JPanel {
      public Header() {
         this.setPreferredSize(new Dimension(550, 105));
         this.setLayout(new BorderLayout(15, 0));
         this.add(this.createLeftPanel(), "West");
         this.add(this.createRightPanel(), "Center");
         this.setBorder(Borders.empty(24, 24, 0, 24));
         this.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
      }

      private JPanel createRightPanel() {
         JPanel rightPanel = new JPanel(new GridLayout(3, 1));
         JPanel darkMatterPanel = this.createDarkMatterPanel(TaskPreview.this.task.getReward());
         darkMatterPanel.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
         JPanel titlePanel = this.createTaskTitlePanel(TaskPreview.this.task.getTitle());
         titlePanel.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
         JPanel taskDetailsPanel = this.createTaskDetailsPanel(
            TaskPreview.this.task.getQuestTitle(), TaskPreview.this.task.getLevel(), TaskPreview.this.task.getLesson()
         );
         taskDetailsPanel.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
         rightPanel.add(darkMatterPanel);
         rightPanel.add(titlePanel);
         rightPanel.add(taskDetailsPanel);
         rightPanel.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
         return rightPanel;
      }

      private JPanel createLeftPanel() {
         JPanel leftPanel = new JPanel(new GridLayout(1, 1));
         Image teacherImage = PluginImageUtil.getTaskPreviewTeacher(TaskPreview.this.task.getTeacher());
         Image taskStatusImage = PluginImageUtil.getTaskPreviewStatus(TaskPreview.this.task.getTaskStatus());
         Image image = PluginImageUtil.combineTeacherAndStatusImages(teacherImage, taskStatusImage);
         JBImageIcon imageIcon = IconUtil.createImageIcon(image);
         leftPanel.add(new JLabel(imageIcon));
         leftPanel.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
         return leftPanel;
      }

      private JPanel createDarkMatterPanel(int darkMatterValue) {
         JPanel darkMatterPanel = new JPanel(new FlowLayout(0, 0, 0));
         darkMatterPanel.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
         JPanel leftPart = new JPanel(new GridLayout(1, 1, 0, 0));
         JLabel leftPartLabel = new JLabel();
         leftPartLabel.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskPreviewTask())));
         leftPartLabel.setText(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task"));
         leftPartLabel.setPreferredSize(new Dimension(81, 24));
         leftPartLabel.setFont(leftPartLabel.getFont().deriveFont(1, 14.0F));
         leftPartLabel.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_1);
         leftPart.add(leftPartLabel);
         leftPart.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
         JPanel rightPart = new JPanel(new GridLayout(1, 1));
         JLabel rightPartLabel = new JLabel();
         rightPartLabel.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskPreviewDarkMatter())));
         rightPartLabel.setText("x" + darkMatterValue);
         rightPartLabel.setFont(rightPartLabel.getFont().deriveFont(1, 14.0F));
         rightPartLabel.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_1);
         rightPart.add(rightPartLabel);
         rightPart.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
         darkMatterPanel.add(leftPart);
         darkMatterPanel.add(this.createVerticalLine());
         darkMatterPanel.add(rightPart);
         return darkMatterPanel;
      }

      private JLabel createVerticalLine() {
         JLabel label = new JLabel();
         BufferedImage image = ImageUtil.createImage(17, 16, 2);
         Graphics graphics = image.getGraphics();
         graphics.setColor(PluginColorUtil.TASK_PREVIEW_VERTICAL_LINE);
         graphics.drawLine(8, 0, 8, 15);
         graphics.dispose();
         label.setIcon(IconUtil.createImageIcon(image));
         return label;
      }

      private JPanel createTaskTitlePanel(String taskTitle) {
         JPanel titlePanel = new JPanel(new GridLayout(1, 1));
         JLabel titleLabel = new JLabel();
         titleLabel.setText(taskTitle);
         titleLabel.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_2);
         titleLabel.setFont(titleLabel.getFont().deriveFont(1, 18.0F));
         titlePanel.add(titleLabel);
         return titlePanel;
      }

      private JPanel createTaskDetailsPanel(String questTitle, int taskLevel, int taskLesson) {
         JPanel taskDetailsPanel = new JPanel(new GridLayout(1, 1));
         JLabel taskDetailsLabel = new JLabel();
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         String pattern = localizer.getString(TaskPlace.previewKey(taskLevel, taskLesson));
         taskDetailsLabel.setText(String.format(pattern, TaskPlace.previewArguments(questTitle, taskLevel, taskLesson)));
         taskDetailsLabel.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_1);
         taskDetailsPanel.add(taskDetailsLabel);
         return taskDetailsPanel;
      }
   }

   private class TaskPreviewContent extends JPanel {
      JPanel content = new JPanel();

      public TaskPreviewContent() {
         this.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
         this.content.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
         this.content.setPreferredSize(new Dimension(550, 402));
         this.content.add(new LoadingPanel());
         this.add(this.content);
         CompletableFuture<TaskConditionInfo> taskCondition = PluginHttpClient.getInstance().getTaskCondition(TaskPreview.this.task.getKey());
         if (Objects.isNull(taskCondition)) {
            TaskPreview.this.LOG.log(Level.SEVERE, String.format("Task condition for task %s is null.", TaskPreview.this.task.getKey()));
         } else {
            TaskPreview.this.LOG.log(Level.INFO, String.format("Task condition for task %s received.", TaskPreview.this.task.getKey()));
            taskCondition.whenComplete(
               SafeCallback.guarded(
                  "task condition preview for " + TaskPreview.this.task.getKey(),
                  TaskPreview.this.LOG,
                  new TaskConditionHandler(TaskPreview.this.task, this.content)
               )
            );
         }
      }
   }
}
