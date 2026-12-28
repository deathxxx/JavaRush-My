package com.homework.plugin.popup.help;

import com.homework.plugin.northpanel.PluginMouseAdapter;
import com.homework.plugin.popup.HoverableMenuItem;
import com.homework.plugin.popup.PopupContent;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.TaskResetService;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.ui.PluginNotifications;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.Color;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class Help extends PopupContent {
   private final TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);

   public Help() {
      this.setLayout(new BoxLayout(this, 1));
      Color bgColor = PluginColorUtil.POPUP_BG;
      this.setBackground(bgColor);
      JPanel container = new JPanel();
      container.setLayout(new BoxLayout(container, 1));
      container.setBackground(bgColor);
      container.setBorder(Borders.empty(6, 1));
      String host = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("host");
      final String discussionPattern = "https://" + host + "/tasks/%s#discussion";
      HoverableMenuItem discussOnForum = new HoverableMenuItem(new PluginMouseAdapter(), new MouseAdapter() {
         @Override
         public void mousePressed(MouseEvent e) {
            Task currentTask = Help.this.taskDispatcher.getCurrentTask();
            if (Objects.nonNull(currentTask)) {
               BrowserUtil.browse(String.format(discussionPattern, currentTask.getKey()));
            }
         }
      });
      final LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      JLabel discussOnForumLabel = new JLabel(localizer.getString("action.help.discuss"), new ImageIcon(PluginImageUtil.getForum()), 2);
      discussOnForumLabel.setIconTextGap(8);
      discussOnForumLabel.setFont(Fonts.label().deriveFont(13.0F));
      discussOnForumLabel.setForeground(PluginColorUtil.POPUP_FONT);
      discussOnForumLabel.setBorder(Borders.empty(6, 16));
      discussOnForum.add(discussOnForumLabel);
      discussOnForum.setAlignmentX(0.0F);
      container.add(discussOnForum);
      final String helpPattern = "https://" + host + "/help/?taskKey=%s";
      HoverableMenuItem help = new HoverableMenuItem(new PluginMouseAdapter(), new MouseAdapter() {
         @Override
         public void mousePressed(MouseEvent e) {
            Task currentTask = Help.this.taskDispatcher.getCurrentTask();
            if (Objects.nonNull(currentTask)) {
               BrowserUtil.browse(String.format(helpPattern, currentTask.getKey()));
            }
         }
      });
      JLabel helpLabel = new JLabel(localizer.getString("action.help.ask"), new ImageIcon(PluginImageUtil.getHelp()), 2);
      helpLabel.setFont(Fonts.label().deriveFont(13.0F));
      helpLabel.setIconTextGap(8);
      helpLabel.setForeground(PluginColorUtil.POPUP_FONT);
      helpLabel.setBorder(Borders.empty(6, 16));
      help.add(helpLabel);
      help.setAlignmentX(0.0F);
      container.add(help);
      HoverableMenuItem resetTask = new HoverableMenuItem(new PluginMouseAdapter(), new MouseAdapter() {
         @Override
         public void mousePressed(MouseEvent e) {
            Task currentTask = Help.this.taskDispatcher.getCurrentTask();
            if (Objects.nonNull(currentTask)) {
               ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).closeActivePopup(e);
               TaskResetService resetService = (TaskResetService)ApplicationManager.getApplication().getService(TaskResetService.class);
               resetService.resetTask(currentTask);
            } else {
               ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).closeActivePopup(e);
               PluginNotifications.warn(localizer.getString("window.error.title"), localizer.getString("task.not.selected"));
            }
         }
      });
      JLabel resetTaskLabel = new JLabel(localizer.getString("task.reset.label"), new ImageIcon(PluginImageUtil.getReset()), 2);
      resetTaskLabel.setFont(Fonts.label().deriveFont(13.0F));
      resetTaskLabel.setIconTextGap(8);
      resetTaskLabel.setForeground(PluginColorUtil.POPUP_FONT);
      resetTaskLabel.setBorder(Borders.empty(6, 16));
      resetTask.add(resetTaskLabel);
      resetTask.setAlignmentX(0.0F);
      container.add(resetTask);
      container.setAlignmentX(0.0F);
      this.add(container);
   }
}
