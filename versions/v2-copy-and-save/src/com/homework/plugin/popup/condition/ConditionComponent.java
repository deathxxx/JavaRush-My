package com.homework.plugin.popup.condition;

import com.homework.plugin.client.dto.TaskConditionInfo;
import com.homework.plugin.client.dto.TaskValidationRequirementInfo;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginColorUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.Arrays;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Scrollable;

public class ConditionComponent extends JPanel implements Scrollable {
   public ConditionComponent(TaskConditionInfo taskConditionInfo) {
      BoxLayout boxLayout = new BoxLayout(this, 1);
      this.setLayout(boxLayout);
      JLabel condition = new JLabel(this.wrapWithHtml(taskConditionInfo.conditionHtml));
      condition.setFont(Fonts.label().deriveFont(13.0F));
      condition.setBorder(Borders.empty(4, 24));
      condition.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_3);
      this.add(condition);
      TaskValidationRequirementInfo[] requirements = taskConditionInfo.requirements;
      if (requirements != null && requirements.length > 0) {
         JLabel requirementsLabel = new JLabel();
         String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("task.requirements");
         requirementsLabel.setText(this.wrapWithHtml(text + ":"));
         requirementsLabel.setFont(Fonts.label().deriveFont(1, 13.0F));
         requirementsLabel.setBorder(Borders.empty(4, 24));
         requirementsLabel.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_3);
         this.add(requirementsLabel);

         for (int i = 0; i < requirements.length; i++) {
            JLabel requirementLabel = new JLabel(this.wrapWithHtml(i + 1 + ". " + HtmlSafeText.escape(requirements[i].description)));
            requirementLabel.setFont(Fonts.label().deriveFont(13.0F));
            requirementLabel.setBorder(Borders.empty(4, 24));
            requirementLabel.setForeground(PluginColorUtil.TASK_PREVIEW_FONT_3);
            this.add(requirementLabel);
         }

         this.setBorder(Borders.emptyBottom(24));
         this.setBackground(PluginColorUtil.TASK_PREVIEW_BG_1);
      }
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
}
