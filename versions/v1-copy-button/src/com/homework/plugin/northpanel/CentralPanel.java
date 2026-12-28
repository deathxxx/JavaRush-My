package com.homework.plugin.northpanel;

import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.component.DialogButton;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.popup.PluginPopupFactory;
import com.homework.plugin.service.CorrectSolutionService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.NextTaskNavigator;
import com.homework.plugin.service.PluginPlatform;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.PublishService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.TaskValidationService;
import com.homework.plugin.service.lang.PluginPlatformService;
import com.homework.plugin.service.lang.StyleCheckService;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PopupShow;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.keymap.KeymapUtil;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.ui.awt.RelativePoint;
import com.intellij.util.ui.JBEmptyBorder;
import com.intellij.util.ui.JBUI.Borders;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.Point;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.MatteBorder;

public class CentralPanel extends NorthPanelPart {
   public CentralPanel(NorthPanelVisualisationMode visualisationMode) {
      this.setLayout(new BoxLayout(this, 2));
      this.visualizationMap.put(NorthPanelVisualisationMode.TASK_SELECTION, new CentralPanel.TaskSelectionPanel());
      this.visualizationMap.put(NorthPanelVisualisationMode.TASK_SOLVING, new CentralPanel.TaskSolvingPanel());
      this.visualizationMap.put(NorthPanelVisualisationMode.DEBUG, new CentralPanel.DebugPanel());
      this.visualizationMap.put(NorthPanelVisualisationMode.PREPARATION, new CentralPanel.PreparationPanel());

      for (NorthPanelVisualisationMode northPanelVisualisationMode : this.visualizationMap.keySet()) {
         this.visualizationMap.get(northPanelVisualisationMode).setVisible(visualisationMode == northPanelVisualisationMode);
         this.add(this.visualizationMap.get(northPanelVisualisationMode));
      }

      this.setPreferredSize(new Dimension((int)this.getPreferredSize().getWidth(), 64));
   }

   private static String withShortcut(String text, String actionId) {
      try {
         AnAction action = ActionManager.getInstance().getAction(actionId);
         String shortcut = action == null ? "" : KeymapUtil.getFirstKeyboardShortcutText(action);
         return shortcut.isEmpty() ? text : text + "  (" + shortcut + ")";
      } catch (Exception e) {
         return text;
      }
   }

   private static class DebugPanel extends JPanel {
      public DebugPanel() {
      }
   }

   private static class NorthPanelButton extends JLabel {
      public NorthPanelButton(Image image, String text) {
         int textGap = 33 - image.getHeight(null);
         this.setVerticalTextPosition(3);
         this.setHorizontalTextPosition(0);
         this.setIconTextGap(textGap);
         this.setForeground(PluginColorUtil.NORTH_PANEL_FOREGROUND_2);
         this.setIcon(new ImageIcon(image));
         this.setText(text);
         JBEmptyBorder empty = Borders.empty(8, 12);
         MatteBorder matteBorder = BorderFactory.createMatteBorder(0, 0, 0, 1, PluginColorUtil.NORTH_PANEL_BORDER_2);
         CompoundBorder compoundBorder = BorderFactory.createCompoundBorder(matteBorder, empty);
         this.setBorder(compoundBorder);
         this.addMouseListener(new PluginMouseAdapter());
      }
   }

   private static class PreparationPanel extends JPanel {
      public PreparationPanel() {
         this.setBackground(PluginColorUtil.NORTH_PANEL_BG_1);
      }
   }

   private static class TaskSelectionPanel extends JPanel {
      private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

      public TaskSelectionPanel() {
         this.setLayout(new FlowLayout(0, 8, 1));
         this.setBackground(PluginColorUtil.NORTH_PANEL_BG_1);
         JLabel titleLabel = new JLabel();
         String select = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task.select");
         titleLabel.setText(select);
         titleLabel.setBorder(Borders.emptyLeft(18));
         titleLabel.setFont(titleLabel.getFont().deriveFont(14.0F));
         titleLabel.setPreferredSize(new Dimension((int)titleLabel.getPreferredSize().getWidth() + 18, 64));
         titleLabel.setForeground(PluginColorUtil.NORTH_PANEL_FOREGROUND_2);
         this.add(titleLabel);
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         DialogButton continueButton = new DialogButton(localizer.getString("task.continue"), true, 160, 36, 18);
         continueButton.setToolTipText(localizer.getString("task.continue.hint"));
         continueButton.setVisible(false);
         continueButton.addActionListener(event -> {
            continueButton.setEnabled(false);
            NextTaskNavigator.openFirst();
         });
         this.add(continueButton);
         Timer refresh = new Timer(2000, event -> {
            try {
               continueButton.setVisible(NextTaskNavigator.hasFirst());
               continueButton.setEnabled(!NextTaskNavigator.isOpeningFirst());
            } catch (Exception failure) {
               ((Timer)event.getSource()).stop();
               Failures.logUnlessCancelled(LOG, "Continue button cannot ask the tree", failure);
            }
         });
         refresh.setRepeats(true);
         this.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & 4L) != 0L) {
               if (this.isShowing()) {
                  try {
                     continueButton.setVisible(NextTaskNavigator.hasFirst());
                     continueButton.setEnabled(!NextTaskNavigator.isOpeningFirst());
                  } catch (Exception failure) {
                     Failures.logUnlessCancelled(LOG, "Continue button cannot ask the tree on show", failure);
                  }

                  refresh.start();
               } else {
                  refresh.stop();
               }
            }
         });
      }
   }

   private static class TaskSolvingPanel extends JPanel {
      private final TaskValidationService validationService = (TaskValidationService)ApplicationManager.getApplication()
         .getService(TaskValidationService.class);
      private final PublishService publishService = (PublishService)ApplicationManager.getApplication().getService(PublishService.class);
      private final TaskRunDebugService runDebugService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(TaskRunDebugService.class);
      private final TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
      private final StyleCheckService styleCheckService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(StyleCheckService.class);
      private final CorrectSolutionService correctSolutionService = (CorrectSolutionService)ApplicationManager.getApplication()
         .getService(CorrectSolutionService.class);
      private TaskDispatcher.TaskSelectedListener publishVisibility;
      private TaskButtonsVisibility buttonsVisibility;

      public TaskSolvingPanel() {
         this.setLayout(new FlowLayout(0, 0, 0));
         this.setBackground(PluginColorUtil.NORTH_PANEL_BG_2);

         try {
            PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
               .getService(PersistentStateComponent.class);
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            CentralPanel.NorthPanelButton validate = new CentralPanel.NorthPanelButton(
               PluginImageUtil.getValidateButton(), localizer.getString("action.validate")
            );
            validate.setToolTipText(CentralPanel.withShortcut(localizer.getString("pro.validate"), "com.homework.plugin.validate"));
            validate.addMouseListener(PanelClick.onAction(() -> this.validationService.validateTask(this.taskDispatcher.getCurrentTask())));
            this.add(validate);
            CentralPanel.NorthPanelButton correct = new CentralPanel.NorthPanelButton(PluginImageUtil.getCorrectButton(), localizer.getString("action.correct"));
            correct.setToolTipText(localizer.getString("pro.correct"));
            correct.addMouseListener(PanelClick.onAction(this.correctSolutionService::showCorrectSolution));
            this.add(correct);
            CentralPanel.NorthPanelButton help = new CentralPanel.NorthPanelButton(PluginImageUtil.getHelpButton(), localizer.getString("action.help") + " ⌄");
            help.addMouseListener(PanelClick.onPopup(() -> {
               PluginPopupFactory popupFactory = PluginPopupFactory.getInstance();
               JBPopup helpTooltip = popupFactory.createHelpTooltip();
               ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).setActivePopup(helpTooltip);
               PopupShow.later(helpTooltip, popup -> {
                  Point point = RelativePoint.getSouthWestOf(help).getScreenPoint();
                  point.y++;
                  point.x = (int)(point.x - (popup.getContent().getPreferredSize().getWidth() / 2.0 - help.getPreferredSize().getWidth() / 2.0));
                  return new RelativePoint(point);
               }, help);
            }));
            this.add(help);
            ProfessionInfo profession = settings.getProfessionOrUnknown();
            PluginPlatform platform = TaskButtons.platformOf(
               ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class)).getService(PluginPlatformService.class)
            );
            TaskButtons.Shown course = TaskButtons.byCourse(profession, platform);
            CentralPanel.NorthPanelButton run = null;
            if (course.run()) {
               run = new CentralPanel.NorthPanelButton(PluginImageUtil.getRunButton(), localizer.getString("action.run"));
               run.addMouseListener(PanelClick.onAction(() -> RunClick.run(this.taskDispatcher.getCurrentTask(), this.runDebugService)));
               this.add(run);
            }

            CentralPanel.NorthPanelButton debug = null;
            if (course.debug()) {
               debug = new CentralPanel.NorthPanelButton(PluginImageUtil.getDebugButton(), localizer.getString("action.debug"));
               debug.addMouseListener(PanelClick.onAction(() -> RunClick.debug(this.taskDispatcher.getCurrentTask(), this.runDebugService)));
               this.add(debug);
            }

            CentralPanel.NorthPanelButton analyze = null;
            if (course.styleCheck()) {
               analyze = new CentralPanel.NorthPanelButton(PluginImageUtil.getAnalyzeButton(), localizer.getString("action.analyze"));
               analyze.setToolTipText(CentralPanel.withShortcut(localizer.getString("pro.style.check"), "com.homework.plugin.analyze"));
               analyze.addMouseListener(PanelClick.onAction(() -> this.styleCheckService.processStyleCheck(this.taskDispatcher.getCurrentTask())));
               this.add(analyze);
            }

            this.buttonsVisibility = new TaskButtonsVisibility(profession, platform, run, debug, analyze);
            this.buttonsVisibility.taskSelected(this.taskDispatcher.peekCurrentTask());
            this.taskDispatcher.addTaskSelectedListener(this.buttonsVisibility);
            this.taskDispatcher.addTaskFilesOnDiskListener(this.buttonsVisibility);
            boolean isFrontEnd = CourseButtons.isFrontEnd(profession);
            if (platform == PluginPlatform.INTELLIJ && !isFrontEnd) {
               CentralPanel.NorthPanelButton publish = new CentralPanel.NorthPanelButton(
                  PluginImageUtil.getPublishButton(), localizer.getString("action.publish")
               );
               publish.setToolTipText(localizer.getString("pro.publish"));
               publish.addMouseListener(PanelClick.onAction(() -> this.publishService.publishTask(this.taskDispatcher.getCurrentTask())));
               this.add(publish);
               publish.setVisible(PublishButton.shownFor(this.taskDispatcher.peekCurrentTask()));
               this.publishVisibility = task -> publish.setVisible(PublishButton.shownFor(task));
               this.taskDispatcher.addTaskSelectedListener(this.publishVisibility);
            }

            CentralPanel.NorthPanelButton changeTask = new CentralPanel.NorthPanelButton(
               PluginImageUtil.getChangeTaskButton(), localizer.getString("action.change.task")
            );
            changeTask.setToolTipText(localizer.getString("pro.change"));
            changeTask.addMouseListener(PanelClick.onAction(this.taskDispatcher::processChangeTask));
            this.add(changeTask);
         } catch (Exception e) {
            Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
            LOG.log(Level.SEVERE, "Error while creating TaskSolvingPanel.", e);
         }
      }
   }
}
