package com.homework.plugin.popup.condition;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.PremiumRequired;
import com.homework.plugin.client.dto.TaskConditionInfo;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.synchronizer.SynchronizeManager;
import com.homework.plugin.task.SubscriptionName;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.IconUtil;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class TaskConditionHandler implements BiConsumer<TaskConditionInfo, Throwable> {
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final Task task;
   private final JPanel contentPanel;

   public TaskConditionHandler(Task task, JPanel contentPanel) {
      this.task = task;
      this.contentPanel = contentPanel;
   }

   public void accept(TaskConditionInfo taskConditionInfo, Throwable throwable) {
      if (Objects.nonNull(throwable)) {
         this.LOG.log(Level.SEVERE, String.format("Error while retrieving Task condition for task %s", this.task.getKey()), throwable);
         ApplicationManager.getApplication()
            .invokeLater(
               () -> {
                  LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
                  ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).cancelActivePopup();
                  PluginNotifications.warn(
                     localizer.getString("window.error.title"),
                     String.format(localizer.getString("task.condition.failed"), HtmlSafeText.escape(this.task.getTitle()))
                  );
               },
               PluginUnload.EXPIRED
            );
      } else if (taskConditionInfo.conditionHtml == null) {
         ApplicationManager.getApplication()
            .executeOnPooledThread(
               () -> {
                  PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
                     .getService(PersistentStateComponent.class);
                  MeProfile userInfoSync = PluginHttpClient.getInstance().getUserInfoSync();
                  if (Objects.nonNull(userInfoSync)) {
                     try {
                        if (ProfessionChange.differs(userInfoSync.profession, settings.getProfessionOrUnknown())) {
                           SynchronizeManager.getInstance().synchronizeMeProfile();
                           ApplicationManager.getApplication()
                              .invokeLater(
                                 () -> ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).cancelActivePopup(),
                                 PluginUnload.EXPIRED
                              );
                           return;
                        }
                     } catch (Exception e) {
                        this.LOG.log(Level.SEVERE, "Error during profession validation", e);
                     }
                  }

                  ApplicationManager.getApplication()
                     .invokeLater(
                        () -> {
                           ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).cancelActivePopup();
                           LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
                           if (PremiumRequired.isTaskLocked(taskConditionInfo.premiumRequired)) {
                              PluginNotifications.warn(
                                 localizer.getString("task.condition.unavailable.title"),
                                 String.format(
                                    localizer.getString("task.condition.unavailable.subscription"),
                                    HtmlSafeText.escape(this.task.getTitle()),
                                    ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
                                       .getProperty("subscriptions.link"),
                                    SubscriptionName.of(taskConditionInfo.premiumRequired)
                                 )
                              );
                           } else {
                              PluginNotifications.warn(
                                 localizer.getString("task.condition.unavailable.title"),
                                 String.format(
                                    localizer.getString("task.condition.unavailable"),
                                    HtmlSafeText.escape(this.task.getTitle()),
                                    ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
                                       .getProperty("subscriptions.link")
                                 )
                              );
                           }
                        },
                        PluginUnload.EXPIRED
                     );
               }
            );
      } else {
         this.task.setConditionHtml(taskConditionInfo.conditionHtml);
         this.task.setRequirements(taskConditionInfo.requirements);
         ApplicationManager.getApplication().invokeLater(() -> {
            this.contentPanel.removeAll();
            this.contentPanel.setLayout(new BorderLayout(0, 0));
            JBScrollPane scrollPane = new JBScrollPane(new ConditionComponent(taskConditionInfo));
            scrollPane.setPreferredSize(new Dimension(550, 292));
            scrollPane.setBorder(Borders.empty());
            this.contentPanel.add(scrollPane, "First");
            JPanel statisticsPanel = this.createStaticsPanel(taskConditionInfo);
            this.contentPanel.add(statisticsPanel, "Last");
            this.contentPanel.validate();
            this.contentPanel.repaint();
         }, PluginUnload.EXPIRED);
      }
   }

   private JPanel createStaticsPanel(TaskConditionInfo taskConditionInfo) {
      JPanel statisticsPanel = new JPanel(new BorderLayout(0, 0));
      JPanel leftSide = new JPanel();
      BoxLayout leftBoxLayout = new BoxLayout(leftSide, 1);
      leftSide.setLayout(leftBoxLayout);
      leftSide.setAlignmentX(0.0F);
      leftSide.setPreferredSize(new Dimension(275, 78));
      JLabel leftSideIcon = new JLabel();
      leftSideIcon.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskPreviewAverageAttempts())));
      leftSideIcon.setAlignmentX(0.5F);
      JLabel leftSideNumber = new JLabel(Integer.toString(taskConditionInfo.totalSolved));
      leftSideNumber.setFont(Fonts.label().deriveFont(1, 18.0F));
      leftSideNumber.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_2);
      leftSideNumber.setAlignmentX(0.5F);
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      JLabel leftSideText = new JLabel(localizer.getString("task.solved.count"));
      leftSideText.setFont(Fonts.label().deriveFont(11.0F));
      leftSideText.setAlignmentX(0.5F);
      leftSideText.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_4);
      leftSide.add(leftSideIcon);
      leftSide.add(leftSideNumber);
      leftSide.add(leftSideText);
      leftSide.setBackground(PluginColorUtil.TASK_PREVIEW_BG_2);
      leftSide.setBorder(Borders.customLine(PluginColorUtil.TASK_PREVIEW_BORDER_LINE, 0, 0, 0, 1));
      JPanel rightSide = new JPanel();
      BoxLayout rightBoxLayout = new BoxLayout(rightSide, 1);
      rightSide.setLayout(rightBoxLayout);
      rightSide.setAlignmentX(0.0F);
      rightSide.setPreferredSize(new Dimension(275, 78));
      JLabel rightSideIcon = new JLabel();
      rightSideIcon.setIcon(IconUtil.createImageIcon(Objects.requireNonNull(PluginImageUtil.getTaskPreviewAverageAttempts())));
      rightSideIcon.setAlignmentX(0.5F);
      JLabel rightSideNumber = new JLabel(Double.toString(taskConditionInfo.averageAttempt));
      rightSideNumber.setFont(Fonts.label().deriveFont(1, 18.0F));
      rightSideNumber.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_2);
      rightSideNumber.setAlignmentX(0.5F);
      JLabel rightSideText = new JLabel(localizer.getString("task.solved.attempts"));
      rightSideText.setFont(Fonts.label().deriveFont(11.0F));
      rightSideText.setAlignmentX(0.5F);
      rightSideText.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_4);
      rightSide.add(rightSideIcon);
      rightSide.add(rightSideNumber);
      rightSide.add(rightSideText);
      rightSide.setBackground(PluginColorUtil.TASK_PREVIEW_BG_2);
      statisticsPanel.add(leftSide, "West");
      statisticsPanel.add(rightSide, "East");
      statisticsPanel.setPreferredSize(new Dimension(550, 110));
      statisticsPanel.setBorder(Borders.empty(16, 0));
      statisticsPanel.setBackground(PluginColorUtil.TASK_PREVIEW_BG_2);
      return statisticsPanel;
   }
}
