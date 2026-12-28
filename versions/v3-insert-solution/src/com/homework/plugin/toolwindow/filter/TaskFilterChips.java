package com.homework.plugin.toolwindow.filter;

import com.homework.plugin.service.FilterService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.ui.PluginColorUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.ui.RoundedLineBorder;
import com.intellij.util.ui.JBUI.Borders;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

public final class TaskFilterChips extends JPanel {
   private final FilterService filterService = (FilterService)ApplicationManager.getApplication().getService(FilterService.class);
   private final List<TaskFilterChips.Chip> chips = new ArrayList<>();

   public TaskFilterChips() {
      super(new WrapLayout(0, 6, 4));
      this.setOpaque(false);
      this.setBorder(Borders.empty(2, 4, 4, 4));
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      this.add(this.chip(localizer.getString("task.select.all"), TaskTree.Filter.ALL));
      this.add(this.chip(localizer.getString("task.select.new"), TaskTree.Filter.NEW));
      this.add(this.chip(localizer.getString("task.select.inprogress"), TaskTree.Filter.IN_PROGRESS));
      this.add(this.chip(localizer.getString("task.select.solved"), TaskTree.Filter.SOLVED));
      this.add(this.chip(localizer.getString("task.select.unavailable"), TaskTree.Filter.UNAVAILABLE));
      this.showState(this.activeNow());
   }

   private TaskFilterChips.Chip chip(String text, TaskTree.Filter filter) {
      TaskFilterChips.Chip chip = new TaskFilterChips.Chip(text, filter);
      this.chips.add(chip);
      return chip;
   }

   private Set<TaskTree.Filter> activeNow() {
      List<TaskTree.Filter> active = this.filterService.getActiveFilters();
      return active != null && !active.isEmpty() ? EnumSet.copyOf(active) : EnumSet.of(TaskTree.Filter.ALL);
   }

   private void showState(Set<TaskTree.Filter> active) {
      for (TaskFilterChips.Chip chip : this.chips) {
         chip.setSelected(active.contains(chip.filter));
      }

      this.repaint();
   }

   private void clicked(TaskFilterChips.Chip chip) {
      Set<TaskTree.Filter> next = FilterChipsRule.afterClick(this.activeNow(), chip.filter, chip.isSelected());
      this.showState(next);
      this.filterService.removeAll();
      this.filterService.addFilters(new ArrayList<>(next));
      this.filterService.commit();
   }

   private final class Chip extends JToggleButton {
      private static final int ARC = 26;
      private static final int HEIGHT = 26;
      final TaskTree.Filter filter;

      Chip(String text, TaskTree.Filter filter) {
         super(text);
         this.filter = filter;
         this.setBorder(new RoundedLineBorder(PluginColorUtil.DIALOG_BUTTON, 26, 1));
         this.setFont(FilterChipText.fontFrom(this.getFont()));
         this.setContentAreaFilled(false);
         this.setFocusPainted(false);
         int textWidth = this.getFontMetrics(this.getFont()).stringWidth(this.getText());
         Dimension size = new Dimension(textWidth + 26, 26);
         this.setPreferredSize(size);
         this.setMinimumSize(size);
         this.addActionListener(event -> TaskFilterChips.this.clicked(this));
      }

      @Override
      protected void paintComponent(Graphics g) {
         Graphics2D g2 = (Graphics2D)g.create();

         try {
            Color text;
            if (this.isSelected()) {
               Graphics2D fill = (Graphics2D)g2.create();

               try {
                  fill.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                  fill.setColor(PluginColorUtil.DIALOG_BUTTON);
                  fill.fillRoundRect(0, 0, this.getWidth() - 1, this.getHeight() - 1, 26, 26);
               } finally {
                  fill.dispose();
               }

               text = PluginColorUtil.DIALOG_BUTTON_FILLED_FONT;
            } else {
               text = PluginColorUtil.DIALOG_BUTTON;
            }

            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, FilterChipText.textAntialiasing());
            g2.setFont(this.getFont());
            g2.setColor(text);
            FontMetrics metrics = g2.getFontMetrics();
            int x = (this.getWidth() - metrics.stringWidth(this.getText())) / 2;
            int y = (this.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(this.getText(), x, y);
         } finally {
            g2.dispose();
         }
      }
   }
}
