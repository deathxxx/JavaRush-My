package com.homework.plugin.panel;

import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.client.dto.TaskValidationRequirementInfo;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.PanelClick;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginFontService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.TaskValidationService;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.ui.VerticalFlowLayout;
import com.intellij.openapi.util.NullUtils;
import com.intellij.ui.JBColor;
import com.intellij.util.IconUtil;
import com.intellij.util.ResourceUtil;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.Scrollable;
import javax.swing.Timer;
import javax.swing.text.html.HTMLEditorKit;

public class SwingConditionPanel extends JPanel implements ConditionPanel, Scrollable {
   private final TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final JLabel loadingGif = new JLabel();
   private final JLabel cancelWaitLabel = new JLabel();
   private Timer offerCancelTimer;
   private final JLabel validationFailedLabel = this.createValidationFailedLabel();
   private final JLabel compilationFailedLabel = this.createCompilationFailedLabel();
   private final JLabel validationEmptyLabel = this.createValidationEmptyLabel();
   private final List<JLabel> verdictLabels = List.of(this.validationFailedLabel, this.compilationFailedLabel, this.validationEmptyLabel);
   private Task task;
   private boolean conditionFailed;
   private final List<JLabel> requirementLabels = new ArrayList<>();
   private static final int STEP_DELAY_MS = 750;
   private Timer requirementAnimation;
   private final List<JLabel> recommendationLabels = new ArrayList<>();

   public SwingConditionPanel(Task task) {
      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      repaintService.registerConditionPanel(this);
      this.task = task;
      this.createContent();
   }

   private void createContent() {
      if (this.task != null) {
         if (this.task.getConditionHtml() != null || this.task.getRequirements() != null && this.task.getRequirements().length != 0) {
            try {
               PluginFontService fontService = (PluginFontService)ApplicationManager.getApplication().getService(PluginFontService.class);
               this.setLayout(new VerticalFlowLayout(0, 0));
               this.setBackground(PluginColorUtil.CONDITION_BG);
               JTextPane title = new JTextPane();
               title.setText(this.task.getTitle().replaceAll("&lt;", "<"));
               title.setFont(Fonts.label().deriveFont(1, fontService.getConditionTitleFontSize()));
               title.setBorder(Borders.empty(4, 8));
               title.setForeground(PluginColorUtil.CONDITION_FONT_1);
               title.putClientProperty("JEditorPane.honorDisplayProperties", Boolean.TRUE);
               title.setEditable(false);
               title.setOpaque(false);
               this.add(title);
               this.add(this.validationFailedLabel);
               this.add(this.compilationFailedLabel);
               this.add(this.validationEmptyLabel);
               Image image = Toolkit.getDefaultToolkit().createImage(ResourceUtil.getResource(this.getClass().getClassLoader(), "/icons", "loading.gif"));
               this.loadingGif.setIcon(new ImageIcon(image));
               this.loadingGif.setHorizontalAlignment(0);
               this.add(this.loadingGif);
               this.loadingGif.setVisible(false);
               LocalizationService cancelLocalizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
               this.cancelWaitLabel.setText(cancelLocalizer.getString("task.validation.stop.waiting"));
               this.cancelWaitLabel.setHorizontalAlignment(0);
               this.cancelWaitLabel.setForeground(PluginColorUtil.CONDITION_FONT_1);
               this.cancelWaitLabel.setFont(Fonts.label().deriveFont(12.0F));
               this.cancelWaitLabel.setBorder(Borders.empty(4, 8));
               this.cancelWaitLabel.setCursor(new Cursor(12));
               this.cancelWaitLabel.setVisible(false);
               if (this.cancelWaitLabel.getMouseListeners().length == 0) {
                  this.cancelWaitLabel
                     .addMouseListener(
                        PanelClick.onAction(
                           () -> ((TaskValidationService)ApplicationManager.getApplication().getService(TaskValidationService.class)).cancelWaiting()
                        )
                     );
               }

               this.add(this.cancelWaitLabel);
               JTextPane condition = new JTextPane();
               condition.setEditorKit(conditionKit());
               condition.setText(this.wrapWithHtml(ConditionStyle.flattenClasses(this.task.getConditionHtml() == null ? "" : this.task.getConditionHtml())));
               condition.setOpaque(false);
               condition.setFont(Fonts.label().deriveFont(fontService.getConditionFontSize()));
               condition.setBorder(Borders.empty(4, 8));
               condition.setForeground(PluginColorUtil.CONDITION_FONT_2);
               condition.putClientProperty("JEditorPane.honorDisplayProperties", Boolean.TRUE);
               condition.setEditable(false);
               this.add(condition);
               this.requirementLabels.clear();
               TaskValidationRequirementInfo[] requirements = this.task.getRequirements() == null
                  ? new TaskValidationRequirementInfo[0]
                  : this.task.getRequirements();
               if (requirements.length > 0) {
                  JLabel requirementsLabel = new JLabel();
                  String requirementsText = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class))
                     .getString("task.requirements");
                  requirementsLabel.setText(this.wrapWithHtml(requirementsText + ":"));
                  requirementsLabel.setFont(Fonts.label().deriveFont(1, fontService.getConditionFontSize()));
                  requirementsLabel.setBorder(Borders.empty(4, 8));
                  requirementsLabel.setForeground(PluginColorUtil.CONDITION_FONT_2);
                  this.add(requirementsLabel);

                  for (int i = 0; i < requirements.length; i++) {
                     JLabel requirementLabel = new JLabel(this.wrapWithHtml(i + 1 + ". " + this.withCode(requirements[i].description)));
                     requirementLabel.setFont(Fonts.label().deriveFont(fontService.getConditionFontSize()));
                     requirementLabel.setBorder(Borders.empty(4, 8));
                     requirementLabel.setForeground(PluginColorUtil.CONDITION_FONT_2);
                     requirementLabel.setIconTextGap(9);
                     requirementLabel.setHorizontalTextPosition(4);
                     requirementLabel.setVerticalTextPosition(0);
                     this.add(requirementLabel);
                     this.requirementLabels.add(requirementLabel);
                  }

                  this.setBorder(Borders.emptyBottom(8));
               }
            } catch (Exception e) {
               this.LOG.log(Level.SEVERE, "Error while creating Condition Panel content.", e);
            }
         } else {
            this.showConditionPlaceholder();
         }
      }
   }

   private JLabel createValidationFailedLabel() {
      JLabel validationFailedLabel = new JLabel() {
         @Override
         public void setBackground(Color bg) {
            super.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
         }
      };
      validationFailedLabel.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
      validationFailedLabel.setOpaque(true);
      validationFailedLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getValidationFailed()));
      String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task.validation.failed");
      validationFailedLabel.setText(this.wrapWithHtml(text));
      validationFailedLabel.setIconTextGap(12);
      validationFailedLabel.setForeground(PluginColorUtil.CONDITION_FAILED_FONT);
      validationFailedLabel.setFont(
         Fonts.label().deriveFont(1, ((PluginFontService)ApplicationManager.getApplication().getService(PluginFontService.class)).getConditionFontSize())
      );
      validationFailedLabel.setBorder(Borders.empty(7, 12));
      validationFailedLabel.setVisible(false);
      return validationFailedLabel;
   }

   private void showConditionPlaceholder() {
      try {
         this.removeAll();
         PluginFontService fontService = (PluginFontService)ApplicationManager.getApplication().getService(PluginFontService.class);
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         this.setLayout(new VerticalFlowLayout(0, 0));
         this.setBackground(PluginColorUtil.CONDITION_BG);
         JTextPane title = new JTextPane();
         title.setText(this.task.getTitle() == null ? "" : this.task.getTitle().replaceAll("&lt;", "<"));
         title.setFont(Fonts.label().deriveFont(1, fontService.getConditionTitleFontSize()));
         title.setBorder(Borders.empty(4, 8));
         title.setForeground(PluginColorUtil.CONDITION_FONT_1);
         title.putClientProperty("JEditorPane.honorDisplayProperties", Boolean.TRUE);
         title.setEditable(false);
         this.add(title);
         this.add(this.validationFailedLabel);
         this.add(this.compilationFailedLabel);
         this.add(this.validationEmptyLabel);
         Image image = Toolkit.getDefaultToolkit().createImage(ResourceUtil.getResource(this.getClass().getClassLoader(), "/icons", "loading.gif"));
         this.loadingGif.setIcon(new ImageIcon(image));
         this.loadingGif.setHorizontalAlignment(0);
         this.add(this.loadingGif);
         this.loadingGif.setVisible(false);
         this.add(this.cancelWaitLabel);
         this.cancelWaitLabel.setVisible(false);
         JLabel explanation = new JLabel(
            this.wrapWithHtml(
               this.conditionFailed
                  ? String.format(localizer.getString("task.condition.failed"), HtmlSafeText.escape(this.task.getTitle() == null ? "" : this.task.getTitle()))
                  : localizer.getString("tasks.level.loading")
            )
         );
         explanation.setFont(Fonts.label().deriveFont(fontService.getConditionFontSize()));
         explanation.setBorder(Borders.empty(8, 8));
         explanation.setForeground(PluginColorUtil.CONDITION_FONT_2);
         this.add(explanation);
      } catch (Exception failure) {
         this.LOG.log(Level.WARNING, "Cannot tell the student that the condition did not arrive", failure);
      }
   }

   @Override
   public void conditionUnavailable() {
      this.conditionFailed = true;
      if (this.task != null && this.task.getConditionHtml() == null) {
         this.showConditionPlaceholder();
         this.revalidate();
         this.repaint();
      }
   }

   private JLabel createValidationEmptyLabel() {
      JLabel label = new JLabel() {
         @Override
         public void setBackground(Color bg) {
            super.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
         }
      };
      label.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
      label.setOpaque(true);
      label.setIcon(IconUtil.createImageIcon(PluginImageUtil.getValidationFailed()));
      String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task.validation.empty");
      label.setText(this.wrapWithHtml(text));
      label.setIconTextGap(12);
      label.setForeground(PluginColorUtil.CONDITION_FAILED_FONT);
      label.setFont(
         Fonts.label().deriveFont(1, ((PluginFontService)ApplicationManager.getApplication().getService(PluginFontService.class)).getConditionFontSize())
      );
      label.setBorder(Borders.empty(7, 12));
      label.setVisible(false);
      return label;
   }

   private JLabel createCompilationFailedLabel() {
      JLabel validationFailedLabel = new JLabel() {
         @Override
         public void setBackground(Color bg) {
            super.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
         }
      };
      validationFailedLabel.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
      validationFailedLabel.setOpaque(true);
      validationFailedLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getValidationFailed()));
      String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task.compilation.failed");
      validationFailedLabel.setText(this.wrapWithHtml(text));
      validationFailedLabel.setIconTextGap(12);
      validationFailedLabel.setForeground(PluginColorUtil.CONDITION_FAILED_FONT);
      validationFailedLabel.setFont(
         Fonts.label().deriveFont(1, ((PluginFontService)ApplicationManager.getApplication().getService(PluginFontService.class)).getConditionFontSize())
      );
      validationFailedLabel.setBorder(Borders.empty(7, 12));
      validationFailedLabel.setVisible(false);
      return validationFailedLabel;
   }

   private void clearContent() {
      this.removeAll();
      this.verdictLabels.forEach(label -> label.setVisible(false));
   }

   @Override
   public void animateValidationResult(TaskRunResult taskRunResult, Task validatedTask) {
      ApplicationManager.getApplication().invokeLater(() -> this.showValidationResult(taskRunResult, validatedTask, false), PluginUnload.EXPIRED);
   }

   @Override
   public void applyValidationOutcomeOnly(TaskRunResult taskRunResult, Task validatedTask) {
      ApplicationManager.getApplication().invokeLater(() -> this.showValidationResult(taskRunResult, validatedTask, true), PluginUnload.EXPIRED);
   }

   private void showValidationResult(TaskRunResult taskRunResult, Task validatedTask, boolean waitCancelled) {
      try {
         String shownKey = this.task == null ? null : this.task.getKey();
         String validatedKey = validatedTask == null ? null : validatedTask.getKey();
         boolean animateHere = ValidationWait.mayAnimate(waitCancelled, VerdictRouting.shouldAnimate(shownKey, validatedKey));
         if (!animateHere) {
            this.LOG.log(Level.INFO, "Verdict for " + validatedKey + " arrived while " + shownKey + " is shown; the requirements are not animated");
            boolean solved = taskRunResult != null
               && taskRunResult.validationResult != null
               && Boolean.TRUE.equals(taskRunResult.validationResult.validationStatus);
            if (solved && validatedTask != null) {
               this.taskDispatcher.taskSolved(validatedTask, taskRunResult.validationResult, false);
            } else if (validatedTask != null) {
               LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
               PluginNotifications.warn(
                  localizer.getString("task.validation.failed"),
                  String.format(localizer.getString("task.validation.failed.other"), HtmlSafeText.escape(validatedTask.getTitle()))
               );
            }

            return;
         }

         this.stopRequirementAnimation();
         PluginFontService fontService = (PluginFontService)ApplicationManager.getApplication().getService(PluginFontService.class);
         this.validationFailedLabel.setVisible(false);
         this.compilationFailedLabel.setVisible(false);
         this.validationEmptyLabel.setVisible(false);
         this.clearRecommendations();
         if (taskRunResult.compilationResult != null && Boolean.FALSE.equals(taskRunResult.compilationResult.compilationStatus)) {
            this.compilationFailedLabel.setVisible(true);
            return;
         }

         if (taskRunResult.validationResult == null || taskRunResult.validationResult.validationRequirements == null) {
            this.LOG.log(Level.SEVERE, "Validation result is empty, nothing to animate");
            this.validationEmptyLabel.setVisible(true);
            this.validate();
            return;
         }

         boolean validationStatus = Boolean.TRUE.equals(taskRunResult.validationResult.validationStatus);
         TaskValidationRequirementInfo[] validationRequirements = taskRunResult.validationResult.validationRequirements;
         List<String> recommendations = new ArrayList<>();
         if (validationRequirements.length < this.requirementLabels.size()) {
            this.clearContent();
            this.createContent();
            this.repaint();
         }

         for (int i = 0; i < validationRequirements.length; i++) {
            TaskValidationRequirementInfo validationRequirement = validationRequirements[i];
            if (this.requirementLabels.size() <= i) {
               JLabel requirementLabel = new JLabel(this.wrapWithHtml(i + 1 + ". " + this.withCode(validationRequirement.description)));
               requirementLabel.setFont(Fonts.label().deriveFont(fontService.getConditionFontSize()));
               requirementLabel.setBorder(Borders.empty(4, 8));
               requirementLabel.setForeground(PluginColorUtil.CONDITION_FONT_2);
               requirementLabel.setIconTextGap(9);
               requirementLabel.setHorizontalTextPosition(4);
               requirementLabel.setVerticalTextPosition(0);
               this.add(requirementLabel);
               this.requirementLabels.add(requirementLabel);
               this.repaint();
            }

            if (isRequirementFailed(validationRequirement)
               && NullUtils.notNull(new Object[]{validationRequirement.recommendation})
               && NullUtils.notNull(new Object[]{validationRequirement.recommendation.description})) {
               recommendations.add(validationRequirement.recommendation.description);
            }
         }

         this.animateRequirements(
            validationRequirements, () -> this.finishValidationResult(validationStatus, recommendations, taskRunResult, fontService, validatedTask)
         );
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while animation Validation Result", e);
      }
   }

   private static boolean isRequirementFailed(TaskValidationRequirementInfo requirement) {
      return requirement.status != TaskValidationRequirementInfo.TaskValidationRequirementStatus.SUCCESS
         && !TaskValidationRequirementInfo.TaskValidationRequirementStatus.isHiddenByServer(requirement.status);
   }

   private void animateRequirements(TaskValidationRequirementInfo[] requirements, Runnable whenDone) {
      int[] step = new int[]{0};
      this.requirementAnimation = new Timer(750, null);
      this.requirementAnimation.setInitialDelay(0);
      this.requirementAnimation.addActionListener(event -> {
         int index = (int)(step[0]++);
         if (index > 0 && index - 1 < this.requirementLabels.size()) {
            JLabel previous = this.requirementLabels.get(index - 1);
            previous.setOpaque(false);
            previous.repaint();
         }

         if (index < requirements.length && index < this.requirementLabels.size()) {
            TaskValidationRequirementInfo requirement = requirements[index];
            JLabel requirementLabel = this.requirementLabels.get(index);
            requirementLabel.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
            requirementLabel.setOpaque(true);
            if (requirement.status == TaskValidationRequirementInfo.TaskValidationRequirementStatus.SUCCESS) {
               requirementLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getValidationRequirementSuccess()));
            } else if (TaskValidationRequirementInfo.TaskValidationRequirementStatus.isHiddenByServer(requirement.status)) {
               requirementLabel.setIcon(null);
            } else {
               requirementLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getValidationRequirementFailed()));
            }

            requirementLabel.repaint();
         } else {
            this.stopRequirementAnimation();
            whenDone.run();
         }
      });
      this.requirementAnimation.start();
   }

   private void stopRequirementAnimation() {
      if (this.requirementAnimation != null) {
         this.requirementAnimation.stop();
         this.requirementAnimation = null;
      }
   }

   private void finishValidationResult(
      boolean validationStatus, List<String> recommendations, TaskRunResult taskRunResult, PluginFontService fontService, Task validatedTask
   ) {
      if (!validationStatus) {
         this.validationFailedLabel.setVisible(true);
         if (!recommendations.isEmpty()) {
            String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task.recommendations");
            JLabel recommendationTittle = new JLabel(this.wrapWithHtml(text + ":"));
            recommendationTittle.setForeground(PluginColorUtil.CONDITION_FONT_1);
            recommendationTittle.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
            recommendationTittle.setFont(Fonts.label().deriveFont(1, fontService.getConditionFontSize()));
            recommendationTittle.setOpaque(true);
            recommendationTittle.setBorder(Borders.empty(10, 16));
            this.add(recommendationTittle);
            this.recommendationLabels.add(recommendationTittle);

            for (String recommendation : recommendations) {
               JLabel recommendationLabel = new JLabel(this.wrapWithHtml(this.withCode(recommendation, validatedTask != null ? validatedTask : this.task)));
               recommendationLabel.setForeground(PluginColorUtil.CONDITION_FONT_1);
               recommendationLabel.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
               recommendationLabel.setOpaque(true);
               recommendationLabel.setFont(Fonts.label().deriveFont(fontService.getConditionFontSize()));
               recommendationLabel.setBorder(Borders.empty(5, 8));
               recommendationLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.createDotImage(14, 14, PluginColorUtil.CONDITION_FONT_1, 4)));
               recommendationLabel.setHorizontalTextPosition(4);
               recommendationLabel.setVerticalTextPosition(1);
               this.recommendationLabels.add(recommendationLabel);
               this.add(recommendationLabel);
            }
         }

         this.validate();
      } else {
         this.taskDispatcher.taskSolved(validatedTask != null ? validatedTask : this.task, taskRunResult.validationResult);
      }
   }

   private void clearRecommendations() {
      for (JLabel recommendationLabel : this.recommendationLabels) {
         this.remove(recommendationLabel);
      }

      this.recommendationLabels.clear();
      this.validate();
      this.repaint();
   }

   @Override
   public void startLoadingAnimation() {
      this.loadingGif.setVisible(true);
      this.cancelWaitLabel.setVisible(false);
      if (this.offerCancelTimer != null) {
         this.offerCancelTimer.stop();
      }

      this.offerCancelTimer = new Timer(20000, event -> {
         if (this.loadingGif.isVisible()) {
            this.cancelWaitLabel.setVisible(true);
            this.revalidate();
            this.repaint();
         }
      });
      this.offerCancelTimer.setRepeats(false);
      this.offerCancelTimer.start();
      this.repaint();
   }

   @Override
   public void stopLoadingAnimation() {
      this.loadingGif.setVisible(false);
      this.cancelWaitLabel.setVisible(false);
      if (this.offerCancelTimer != null) {
         this.offerCancelTimer.stop();
         this.offerCancelTimer = null;
      }

      this.repaint();
   }

   private String withCode(String text) {
      return this.withCode(text, this.task);
   }

   private String withCode(String text, Task source) {
      String conditionHtml = source == null ? null : source.getConditionHtml();
      return RequirementText.highlight(
         text, RequirementText.codeWordsOf(conditionHtml), !JBColor.isBright(), EditorColorsManager.getInstance().getGlobalScheme().getEditorFontName()
      );
   }

   private String wrapWithHtml(String html) {
      html = html.replaceAll("<mark.*?>", "<i>").replaceAll("</mark.*?>", "</i>").replaceAll("&apos", "'");
      return "<html>" + html + "</html>";
   }

   private static HTMLEditorKit conditionKit() {
      return ConditionStyle.kit(!JBColor.isBright(), EditorColorsManager.getInstance().getGlobalScheme().getEditorFontName());
   }

   @Override
   public Dimension getPreferredScrollableViewportSize() {
      Double height = Arrays.stream(this.getComponents()).map(component -> component.getPreferredSize().getHeight()).reduce(Double::sum).orElse(-1.0);
      return new Dimension(550, height.intValue());
   }

   @Override
   public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
      return 10;
   }

   @Override
   public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
      return 10;
   }

   @Override
   public boolean getScrollableTracksViewportWidth() {
      return true;
   }

   @Override
   public boolean getScrollableTracksViewportHeight() {
      return false;
   }

   @Override
   public Task getTask() {
      return this.task;
   }

   @Override
   public void setTask(Task task) {
      if (task != this.task) {
         this.conditionFailed = false;
      }

      this.task = task;
   }

   @Override
   public void notifyTaskChanged(Task task) {
      this.setTask(task);
      this.clearContent();
      this.createContent();
      this.repaint();
   }

   @Override
   public void refresh() {
      List<Boolean> wasVisible = this.verdictLabels.stream().map(Component::isVisible).toList();
      this.clearContent();
      this.createContent();
      float size = ((PluginFontService)ApplicationManager.getApplication().getService(PluginFontService.class)).getConditionFontSize();
      this.verdictLabels.forEach(label -> label.setFont(label.getFont().deriveFont(1, size)));

      for (int i = 0; i < this.verdictLabels.size(); i++) {
         this.verdictLabels.get(i).setVisible(wasVisible.get(i));
      }

      this.repaint();
   }
}
