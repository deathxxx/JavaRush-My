package com.homework.plugin.service;

import com.homework.plugin.component.ToggleDayNightButton;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.popup.JBPopup;
import java.awt.Color;
import java.awt.Container;
import java.awt.event.InputEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

public final class PluginRegistry {
   private Project currentProject;
   private JBPopup activePopup;
   private final List<ToggleDayNightButton> toggleDayNightButtons = new ArrayList<>();
   private final List<JLabel> userAvatarLabels = new ArrayList<>();
   private final List<JLabel> userBigAvatarLabels = new ArrayList<>();
   private Color toggleDayNightBg;

   public Project getCurrentProject() {
      return this.currentProject;
   }

   public void setCurrentProject(Project currentProject) {
      this.currentProject = currentProject;
   }

   public JBPopup getActivePopup() {
      return this.activePopup;
   }

   public void closeActivePopup(InputEvent e) {
      if (Objects.nonNull(this.activePopup)) {
         this.activePopup.closeOk(e);
      }
   }

   public void cancelActivePopup() {
      if (Objects.nonNull(this.activePopup)) {
         this.activePopup.cancel();
      }
   }

   public void setActivePopup(JBPopup activePopup) {
      if (this.activePopup != null && this.activePopup.canClose()) {
         this.activePopup.cancel();
      }

      this.activePopup = activePopup;
   }

   public void registerToggleDayNightButton(ToggleDayNightButton toggleDayNightButton) {
      this.toggleDayNightButtons.add(toggleDayNightButton);
   }

   public List<ToggleDayNightButton> getToggleDayNightContainerList() {
      return this.toggleDayNightButtons;
   }

   public void registerUserAvatarLabel(JLabel avatarLabel) {
      this.userAvatarLabels.add(avatarLabel);
   }

   public List<JLabel> getUserAvatarLabels() {
      return this.userAvatarLabels;
   }

   public void forgetComponentsUnder(Container root) {
      if (root != null) {
         this.toggleDayNightButtons.removeIf(button -> SwingUtilities.isDescendingFrom(button, root));
         this.userAvatarLabels.removeIf(label -> SwingUtilities.isDescendingFrom(label, root));
         this.userBigAvatarLabels.removeIf(label -> SwingUtilities.isDescendingFrom(label, root));
      }
   }

   public void registerUserBigAvatarLabel(JLabel avatarLabel) {
      this.userBigAvatarLabels.add(avatarLabel);
   }

   public List<JLabel> getUserBigAvatarLabels() {
      return this.userBigAvatarLabels;
   }
}
