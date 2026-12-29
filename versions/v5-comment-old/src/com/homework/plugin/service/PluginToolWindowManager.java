package com.homework.plugin.service;

import com.homework.plugin.panel.PanelContainer;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.ProjectKeys;
import com.homework.plugin.util.WriteIntent;
import com.intellij.ide.ui.UISettings;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.util.NullUtils;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;

public final class PluginToolWindowManager {
   static final String TASKS = "Tasks";
   static final String CONDITION = "Condition";
   private static final Key<Boolean> PRIMED = ProjectKeys.create("javarush.plugin.toolWindowsPrimed");
   private static final Key<JSplitPane> TASKS_SPLIT = ProjectKeys.create("javarush.plugin.tasksSplitPane");
   private static final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   private static PluginToolWindowManager instance;
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);

   private PluginToolWindowManager() {
   }

   public static PluginToolWindowManager getInstance() {
      if (instance == null) {
         instance = new PluginToolWindowManager();
      }

      return instance;
   }

   public void showTaskToolWindow() {
      this.later("Tasks", ToolWindow::show);
   }

   public void hideTaskToolWindow() {
      this.later("Tasks", ToolWindow::hide);
   }

   public void showConditionToolWindow() {
      this.later("Condition", ToolWindow::show);
   }

   public void showConditionForCheck(long check) {
      Project project = this.pluginRegistry.getCurrentProject();
      lookWithTerminalLater(project, (condition, terminal) -> {
         boolean hides = ConditionReveal.crowdsTerminal(placeOf(condition), condition.isVisible(), terminal);
         ConditionMarks.checkStarted(condition, hides ? check : null);
         if (!hides) {
            later(project, "Condition", ToolWindow::show);
         }
      });
   }

   public void markConditionForCheck(long check, ConditionReveal.Mark mark) {
      this.later("Condition", condition -> ConditionMarks.verdict(condition, check, mark));
   }

   public static void conditionShown(ToolWindow condition) {
      ConditionMarks.shown(condition);
   }

   public void forgetConditionMark() {
      this.later("Condition", ConditionMarks::shown);
   }

   public void showConditionTab() {
      PanelContainer panelContainer = repaintService.getPanelContainer();
      if (NullUtils.notNull(new Object[]{panelContainer})) {
         panelContainer.showCondition();
      }
   }

   public void showStyleCheckTab() {
      PanelContainer panelContainer = repaintService.getPanelContainer();
      if (NullUtils.notNull(new Object[]{panelContainer})) {
         panelContainer.showStyleCheck();
      }
   }

   public void hideConditionToolWindow() {
      this.later("Condition", ToolWindow::hide);
   }

   public void hideConditionToolWindow(Project project) {
      later(project, "Condition", ToolWindow::hide);
   }

   public void showProjectToolWindow() {
      this.later("Project", ToolWindow::show);
   }

   public void hideProjectToolWindow() {
      this.later("Project", ToolWindow::hide);
   }

   private void later(String id, Consumer<ToolWindow> action) {
      later(this.pluginRegistry.getCurrentProject(), id, action);
   }

   private static void later(Project project, String id, Consumer<ToolWindow> action) {
      SwingUtilities.invokeLater(PluginUnload.guard(() -> WriteIntent.run(() -> {
         ToolWindow window = windowOf(project, id);
         if (window != null) {
            action.accept(window);
         }
      })));
   }

   public static void lookLater(Project project, String id, Consumer<ToolWindow> look) {
      SwingUtilities.invokeLater(PluginUnload.guard(() -> WriteIntent.run(() -> look.accept(windowOf(project, id)))));
   }

   private static void lookWithTerminalLater(Project project, BiConsumer<ToolWindow, ConditionReveal.Place> look) {
      SwingUtilities.invokeLater(PluginUnload.guard(() -> WriteIntent.run(() -> {
         ToolWindow condition = windowOf(project, "Condition");
         if (condition != null) {
            ToolWindow terminal = windowOf(project, "Terminal");
            look.accept(condition, terminal != null && terminal.isVisible() ? placeOf(terminal) : null);
         }
      })));
   }

   private static ConditionReveal.Place placeOf(ToolWindow window) {
      return new ConditionReveal.Place(window.getAnchor(), window.isSplitMode(), window.getType());
   }

   static ToolWindow windowOf(Project project, String id) {
      return ToolWindowTarget.pick(
         project, PluginToolWindowManager::isOpen, open -> ToolWindowManager.getInstance(open).getToolWindow(id), ToolWindow::isDisposed
      );
   }

   private static boolean isOpen(Project project) {
      return ToolWindowTarget.open(project.isDisposed(), project.isOpen());
   }

   public void initiateToolWindows() {
      Project project = this.pluginRegistry.getCurrentProject();
      boolean primes = ToolWindowTarget.primes(project, PluginToolWindowManager::isOpen, PRIMED);
      if (primes) {
         UISettings.getInstance().setLeftHorizontalSplit(true);
      }

      for (ToolWindowTarget.Step step : ToolWindowTarget.layout(repaintService.getCurrentVisualisationMode(), primes)) {
         if (step.show()) {
            later(project, step.id(), ToolWindow::show);
         } else {
            later(project, step.id(), ToolWindow::hide);
         }
      }
   }

   public void registerTasksViewSplitPane(Project project, JSplitPane contentPane, Disposable window) {
      ToolWindowTarget.keepWhile(project, TASKS_SPLIT, contentPane, window);
   }

   public void restoreTasksViewSplitPaneProportion() {
      JSplitPane tasksViewSplitPane = ToolWindowTarget.pick(
         this.pluginRegistry.getCurrentProject(), PluginToolWindowManager::isOpen, open -> (JSplitPane)open.getUserData(TASKS_SPLIT), pane -> false
      );
      if (tasksViewSplitPane != null) {
         tasksViewSplitPane.setDividerLocation(0.8);
      }
   }
}
