package com.homework.plugin.panel;

import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.lang.StyleCheckService;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.ui.VerticalFlowLayout;
import com.intellij.util.IconUtil;
import com.intellij.util.ResourceUtil;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Map.Entry;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.Timer;

public class SwingStyleCheckPanel extends JPanel implements ConditionPanel, Scrollable {
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final JLabel loadingGif = new JLabel();
   private final JLabel styleCheckErrorsLabel = this.createStyleCheckErrorsLabel();
   private final JLabel compilationFailedLabel = this.createCompilationFailedLabel();
   private final JLabel noStyleCheckResultLabel = this.createNoStyleCheckResultLabel();
   private final JLabel okLabel = this.createOkLabel();
   private Task task;
   private final Queue<JLabel> animationQueue = new LinkedList<>();
   private static final int STEP_DELAY_MS = 750;
   private Timer queueAnimation;
   private StyleCheckService.StyleCheckResult styleCheckResult = null;

   public SwingStyleCheckPanel(Task task) {
      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      repaintService.registerStyleCheckPanel(this);
      this.task = task;
      this.createContent();
   }

   private void createContent() {
      if (this.task != null) {
         try {
            this.setLayout(new VerticalFlowLayout(0, 0));
            this.setBackground(PluginColorUtil.CONDITION_BG);
            JLabel title = new JLabel(this.task.getTitle().replaceAll("&lt;", "<"));
            title.setFont(Fonts.label().deriveFont(1, 15.0F));
            title.setBorder(Borders.empty(4, 8));
            title.setForeground(PluginColorUtil.CONDITION_FONT_1);
            this.add(title);
            this.add(this.styleCheckErrorsLabel);
            this.add(this.compilationFailedLabel);
            this.add(this.okLabel);
            Image image = Toolkit.getDefaultToolkit().createImage(ResourceUtil.getResource(this.getClass().getClassLoader(), "/icons", "loading.gif"));
            this.loadingGif.setIcon(new ImageIcon(image));
            this.loadingGif.setHorizontalAlignment(0);
            this.add(this.loadingGif);
            this.loadingGif.setVisible(false);
            this.add(this.noStyleCheckResultLabel);
            this.setBorder(Borders.emptyBottom(8));
            if (this.styleCheckResult == null) {
               this.showNoStyleCheckResult();
               return;
            }

            if (this.styleCheckResult.getErrors().isEmpty()) {
               this.okLabel.setVisible(true);
               this.okLabel.repaint();
               return;
            }

            boolean isCompilationFailed = this.styleCheckResult
               .getErrors()
               .stream()
               .anyMatch(event -> event.getViolation().getKey().equals("general.exception"));
            if (isCompilationFailed) {
               this.compilationFailedLabel.setVisible(true);
               this.compilationFailedLabel.repaint();
               return;
            }

            this.hideNoStyleCheckResult();
            this.styleCheckErrorsLabel.setVisible(true);
            this.styleCheckErrorsLabel.repaint();
            int filePathOffset = this.taskFilesService.getTaskFilesRootPath(this.task).toString().length() + 1;
            JLabel styleCheckTitle = new JLabel();
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            styleCheckTitle.setText(this.wrapWithHtml(localizer.getString("style.check.result") + ":"));
            styleCheckTitle.setFont(Fonts.label().deriveFont(1, 13.0F));
            styleCheckTitle.setBorder(Borders.empty(4, 8));
            styleCheckTitle.setForeground(PluginColorUtil.CONDITION_FONT_1);
            this.add(styleCheckTitle);
            List<AuditEvent> errors = this.styleCheckResult.getErrors();
            Map<String, List<AuditEvent>> groupedByFileName = errors.stream().collect(Collectors.groupingBy(AuditEvent::getFileName));

            for (Entry<String, List<AuditEvent>> entry : groupedByFileName.entrySet()) {
               String fileName = entry.getKey().substring(filePathOffset);
               JLabel fileNameLabel = new JLabel();
               String fileText = localizer.getString("file");
               fileNameLabel.setText(this.wrapWithHtml(fileText + " " + HtmlSafeText.escape(fileName) + " : "));
               fileNameLabel.setFont(Fonts.label().deriveFont(2, 13.0F));
               fileNameLabel.setBorder(Borders.empty(8, 8, 4, 8));
               fileNameLabel.setForeground(PluginColorUtil.CONDITION_FONT_2);
               fileNameLabel.setVisible(false);
               this.add(fileNameLabel);
               this.animationQueue.add(fileNameLabel);
               List<AuditEvent> fileErrors = entry.getValue();

               for (int i = 0; i < fileErrors.size(); i++) {
                  JLabel styleCheckErrorLabel = new JLabel(this.wrapWithHtml(i + 1 + ". " + HtmlSafeText.escape(fileErrors.get(i).getMessage())));
                  styleCheckErrorLabel.setFont(Fonts.label().deriveFont(13.0F));
                  styleCheckErrorLabel.setBorder(Borders.empty(4, 8));
                  styleCheckErrorLabel.setIconTextGap(9);
                  styleCheckErrorLabel.setHorizontalTextPosition(4);
                  styleCheckErrorLabel.setVerticalTextPosition(1);
                  styleCheckErrorLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getValidationRequirementFailed()));
                  styleCheckErrorLabel.setForeground(PluginColorUtil.CONDITION_FONT_2);
                  styleCheckErrorLabel.setVisible(false);
                  this.add(styleCheckErrorLabel);
                  this.animationQueue.add(styleCheckErrorLabel);
               }
            }

            this.animateQueue();
         } catch (Exception e) {
            this.LOG.log(Level.SEVERE, "Error while creating Condition Panel content.", e);
         }
      }
   }

   private JLabel createStyleCheckErrorsLabel() {
      JLabel validationFailedLabel = new JLabel();
      validationFailedLabel.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
      validationFailedLabel.setOpaque(true);
      validationFailedLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getValidationFailed()));
      String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("style.check.failed");
      validationFailedLabel.setText(this.wrapWithHtml(text));
      validationFailedLabel.setIconTextGap(12);
      validationFailedLabel.setForeground(PluginColorUtil.CONDITION_FAILED_FONT);
      validationFailedLabel.setFont(Fonts.label().deriveFont(1, 13.0F));
      validationFailedLabel.setBorder(Borders.empty(7, 12));
      validationFailedLabel.setVisible(false);
      return validationFailedLabel;
   }

   private JLabel createCompilationFailedLabel() {
      JLabel validationFailedLabel = new JLabel();
      validationFailedLabel.setBackground(PluginColorUtil.CONDITION_FAILED_BG);
      validationFailedLabel.setOpaque(true);
      validationFailedLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getValidationFailed()));
      String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task.compilation.failed");
      validationFailedLabel.setText(this.wrapWithHtml(text));
      validationFailedLabel.setIconTextGap(12);
      validationFailedLabel.setForeground(PluginColorUtil.CONDITION_FAILED_FONT);
      validationFailedLabel.setFont(Fonts.label().deriveFont(1, 13.0F));
      validationFailedLabel.setBorder(Borders.empty(4, 0));
      validationFailedLabel.setVisible(false);
      return validationFailedLabel;
   }

   private JLabel createOkLabel() {
      JLabel okLabel = new JLabel() {
         @Override
         public void setBackground(Color bg) {
            super.setBackground(PluginColorUtil.CONDITION_SUCCESS_BG);
         }
      };
      okLabel.setBackground(PluginColorUtil.CONDITION_SUCCESS_BG);
      okLabel.setOpaque(true);
      okLabel.setIcon(IconUtil.createImageIcon(PluginImageUtil.getValidationSuccess()));
      String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("style.check.passed");
      okLabel.setText(this.wrapWithHtml(text));
      okLabel.setIconTextGap(12);
      okLabel.setForeground(PluginColorUtil.CONDITION_SUCCESS_FONT);
      okLabel.setFont(Fonts.label().deriveFont(1, 13.0F));
      okLabel.setBorder(Borders.empty(7, 12));
      okLabel.setVisible(false);
      return okLabel;
   }

   private JLabel createNoStyleCheckResultLabel() {
      JLabel noResultLabel = new JLabel();
      noResultLabel.setOpaque(true);
      String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("style.check.empty");
      noResultLabel.setText(this.wrapWithHtml(text));
      noResultLabel.setIconTextGap(12);
      noResultLabel.setFont(Fonts.label().deriveFont(1, 13.0F));
      noResultLabel.setForeground(PluginColorUtil.CONDITION_FONT_2);
      noResultLabel.setBorder(Borders.empty(32, 8));
      noResultLabel.setBackground(PluginColorUtil.CONDITION_BG);
      noResultLabel.setVisible(false);
      return noResultLabel;
   }

   private void clearContent() {
      this.removeAll();
      this.styleCheckErrorsLabel.setVisible(false);
      this.compilationFailedLabel.setVisible(false);
      this.okLabel.setVisible(false);
   }

   @Override
   public void animateValidationResult(TaskRunResult taskRunResult, Task validatedTask) {
   }

   @Override
   public void applyValidationOutcomeOnly(TaskRunResult taskRunResult, Task validatedTask) {
   }

   public void animateQueue() {
      this.stopQueueAnimation();
      this.queueAnimation = new Timer(750, null);
      this.queueAnimation.addActionListener(event -> {
         JLabel next = this.animationQueue.poll();
         if (next == null) {
            this.stopQueueAnimation();
         } else {
            next.setVisible(true);
            next.repaint();
         }
      });
      this.queueAnimation.start();
   }

   private void stopQueueAnimation() {
      if (this.queueAnimation != null) {
         this.queueAnimation.stop();
         this.queueAnimation = null;
      }
   }

   private void clearAnimationQueue() {
      this.stopQueueAnimation();
      this.animationQueue.clear();
   }

   @Override
   public void startLoadingAnimation() {
      this.loadingGif.setVisible(true);
      this.repaint();
   }

   @Override
   public void stopLoadingAnimation() {
      this.loadingGif.setVisible(false);
      this.repaint();
   }

   public void showNoStyleCheckResult() {
      this.noStyleCheckResultLabel.setVisible(true);
      this.repaint();
   }

   public void hideNoStyleCheckResult() {
      this.noStyleCheckResultLabel.setVisible(false);
      this.repaint();
   }

   private String wrapWithHtml(String html) {
      return "<html><head><style type=\"text/css\">html {line-height: 20px}</style></head>" + html + "</html>";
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
      this.task = task;
   }

   @Override
   public void notifyTaskChanged(Task task) {
      this.setTask(task);
      this.clearAnimationQueue();
      this.clearContent();
      this.styleCheckResult = null;
      this.createContent();
      this.repaint();
   }

   public void notifyStyleCheckStarted(Task task) {
      this.setTask(task);
      this.hideNoStyleCheckResult();
      this.startLoadingAnimation();
   }

   public void notifyStyleCheckCompleted(Task task, StyleCheckService.StyleCheckResult styleCheckResult) {
      this.setTask(task);
      this.styleCheckResult = styleCheckResult;
      this.stopLoadingAnimation();
      this.clearContent();
      this.createContent();
      this.repaint();
   }

   @Override
   public void conditionUnavailable() {
   }

   @Override
   public void refresh() {
      this.repaint();
   }
}
