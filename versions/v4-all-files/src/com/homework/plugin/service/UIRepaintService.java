package com.homework.plugin.service;

import com.homework.plugin.component.ToggleDayNightButton;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.log.PluginLog;
import com.homework.plugin.northpanel.NorthPanelPart;
import com.homework.plugin.northpanel.NorthPanelVisualisationMode;
import com.homework.plugin.panel.ConditionPanel;
import com.homework.plugin.panel.PanelContainer;
import com.homework.plugin.panel.SwingStyleCheckPanel;
import com.homework.plugin.service.lang.StyleCheckService;
import com.homework.plugin.task.Course2026Folders;
import com.homework.plugin.task.Task;
import com.homework.plugin.toolwindow.filestree.TaskFilesTree;
import com.homework.plugin.ui.PluginImageUtil;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.visualtree.ExpansionSave;
import com.homework.plugin.visualtree.MyTree;
import com.intellij.ide.projectView.ProjectView;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.ui.Splitter;
import com.intellij.openapi.ui.Splitter.DividerPositionStrategy;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ex.ToolWindowEx;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.IconUtil;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.Icon;

public final class UIRepaintService {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private MyTree myTree;
   private ConditionPanel conditionPanel;
   private SwingStyleCheckPanel styleCheckPanel;
   private PanelContainer panelContainer;
   private ToolWindow taskToolWindow;
   private String taskToolWindowId = "Tasks";
   private ToolWindow conditionToolWindow;
   private String conditionToolWindowID = "Condition";
   private TaskFilesTree taskFilesTree;
   private JBScrollPane taskFilesView;
   private NorthPanelVisualisationMode currentVisualisationMode;
   private final Set<NorthPanelPart> northPanelParts = new HashSet<>();
   private final List<Runnable> taskPaneRebuilders = new ArrayList<>();

   public void registerNorthPanelPart(NorthPanelPart northPanelPart) {
      this.northPanelParts.add(northPanelPart);
   }

   public void forgetNorthPanelPart(NorthPanelPart northPanelPart) {
      this.northPanelParts.remove(northPanelPart);
   }

   public void registerMyTree(MyTree myTree) {
      this.myTree = myTree;
   }

   public void removeMyTree(MyTree closing) {
      if (this.myTree == closing) {
         this.myTree = null;
      }
   }

   public void registerTaskPaneRebuilder(Runnable rebuilder) {
      this.taskPaneRebuilders.add(rebuilder);
   }

   public void removeTaskPaneRebuilder(Runnable rebuilder) {
      this.taskPaneRebuilders.remove(rebuilder);
   }

   public void rebuildTaskPane() {
      if (!Objects.nonNull(this.myTree) || !this.myTree.isShowing()) {
         if (!this.taskPaneRebuilders.isEmpty()) {
            ApplicationManager.getApplication().invokeLater(() -> this.taskPaneRebuilders.forEach(Runnable::run), PluginUnload.EXPIRED);
         }
      }
   }

   public void notifyTaskFiltersApplied() {
      if (Objects.nonNull(this.myTree)) {
         this.myTree.refreshRoot();
      }
   }

   public int notifyLevelLabelsChanged() {
      return Objects.nonNull(this.myTree) ? this.myTree.refreshLevelLabels() : 0;
   }

   public void notifyStatusesLanded() {
      if (Objects.nonNull(this.myTree)) {
         this.myTree.reconsiderAutoExpansion();
      }

      this.republishCourse2026Folders();
   }

   public void repaintTaskTreeView() {
      if (Objects.nonNull(this.myTree)) {
         this.myTree.repaint();
      }
   }

   public MyTree getMyTree() {
      return this.myTree;
   }

   public void registerConditionPanel(ConditionPanel conditionPanel) {
      this.conditionPanel = conditionPanel;
   }

   public ConditionPanel getConditionPanel() {
      return this.conditionPanel;
   }

   public void registerStyleCheckPanel(SwingStyleCheckPanel styleCheckPanel) {
      this.styleCheckPanel = styleCheckPanel;
   }

   public SwingStyleCheckPanel getStyleCheckPanel() {
      return this.styleCheckPanel;
   }

   public void registerTaskToolWindow(ToolWindow taskToolWindow) {
      this.taskToolWindow = taskToolWindow;
   }

   public void registerConditionToolWindow(ToolWindow conditionToolWindow) {
      this.conditionToolWindow = conditionToolWindow;
   }

   public void restoreToolWindowsWidth() {
      int stripeWidth = 22;
      int TASK_TOOL_WINDOW_WIDTH = 362 - stripeWidth - 19;
      int CONDITION_TOOL_WINDOW_WIDTH = 280;
      if (Objects.nonNull(this.taskToolWindow)) {
         ToolWindowEx taskToolWindowEx = (ToolWindowEx)this.taskToolWindow;
         Container parent = taskToolWindowEx.getDecorator().getParent();
         if (Objects.nonNull(parent) && parent instanceof Splitter splitter) {
            splitter.setDividerPositionStrategy(DividerPositionStrategy.KEEP_PROPORTION);
            int dividerWidth = splitter.getDividerWidth();
            float proportion = (float)(TASK_TOOL_WINDOW_WIDTH - dividerWidth) / (280 + TASK_TOOL_WINDOW_WIDTH - dividerWidth);
            splitter.setProportion(proportion);
            taskToolWindowEx.stretchWidth(TASK_TOOL_WINDOW_WIDTH - dividerWidth - taskToolWindowEx.getDecorator().getWidth());
            ToolWindowEx conditionToolWindowEx = (ToolWindowEx)this.conditionToolWindow;
            conditionToolWindowEx.stretchWidth(280 - conditionToolWindowEx.getDecorator().getWidth());
            splitter.validate();
            return;
         }

         taskToolWindowEx.stretchWidth(TASK_TOOL_WINDOW_WIDTH - taskToolWindowEx.getDecorator().getWidth());
      }
   }

   public void restoreTaskViewToolWindowsWidth() {
      int stripeWidth = 22;
      int TASK_TOOL_WINDOW_WIDTH = 362 - stripeWidth - 19;
      int CONDITION_TOOL_WINDOW_WIDTH = 280;
      if (Objects.nonNull(this.taskToolWindow)) {
         ToolWindowEx taskToolWindowEx = (ToolWindowEx)this.taskToolWindow;
         Container parent = taskToolWindowEx.getDecorator().getParent();
         if (Objects.nonNull(parent) && parent instanceof Splitter splitter) {
            splitter.setDividerPositionStrategy(DividerPositionStrategy.KEEP_PROPORTION);
            int dividerWidth = splitter.getDividerWidth();
            float proportion = (float)(TASK_TOOL_WINDOW_WIDTH - dividerWidth) / (280 + TASK_TOOL_WINDOW_WIDTH - dividerWidth);
            splitter.setProportion(proportion);
            taskToolWindowEx.stretchWidth(TASK_TOOL_WINDOW_WIDTH - dividerWidth - taskToolWindowEx.getDecorator().getWidth());
            splitter.validate();
            return;
         }

         taskToolWindowEx.stretchWidth(TASK_TOOL_WINDOW_WIDTH - taskToolWindowEx.getDecorator().getWidth());
      }
   }

   public void registerTaskFilesTree(TaskFilesTree taskFilesTree) {
      this.taskFilesTree = taskFilesTree;
   }

   public void repaintTaskFileTree() {
      ifBuilt(this.taskFilesTree, TaskFilesTree::refreshTree);
   }

   public void registerTaskFilesView(JBScrollPane scrollPane) {
      this.taskFilesView = scrollPane;
   }

   public void showTaskFilesView() {
      if (ifBuilt(this.taskFilesView, view -> view.getParent().setVisible(true))) {
         PluginToolWindowManager.getInstance().restoreTasksViewSplitPaneProportion();
      }
   }

   public void hideTaskFilesView() {
      ifBuilt(this.taskFilesView, view -> view.getParent().setVisible(false));
   }

   public void repaintTaskFilesView() {
      ifBuilt(this.taskFilesView, view -> {
         view.setViewportView(this.taskFilesTree);
         view.validate();
         view.repaint();
      });
   }

   public void repaintTaskConditionPanel(Task task) {
      if (this.conditionPanel != null) {
         this.conditionPanel.notifyTaskChanged(task);
      }
   }

   public void repaintTaskStyleCheckPanel(Task task, StyleCheckService.StyleCheckResult styleCheckResult) {
      if (this.styleCheckPanel != null) {
         if (styleCheckResult != null) {
            this.styleCheckPanel.notifyStyleCheckCompleted(task, styleCheckResult);
         } else {
            this.styleCheckPanel.notifyTaskChanged(task);
         }
      }
   }

   public NorthPanelVisualisationMode getCurrentVisualisationMode() {
      if (this.currentVisualisationMode == null) {
         this.currentVisualisationMode = modeByName(this.settings.getLastVisualizationMode());
      }

      return this.currentVisualisationMode;
   }

   static NorthPanelVisualisationMode modeByName(String name) {
      if (name == null) {
         return NorthPanelVisualisationMode.PREPARATION;
      }

      try {
         return NorthPanelVisualisationMode.valueOf(name);
      } catch (IllegalArgumentException unknownMode) {
         PluginLog.warning("Unknown north panel mode in the state: '" + name + "'; falling back to PREPARATION", unknownMode);
         return NorthPanelVisualisationMode.PREPARATION;
      }
   }

   public void setCurrentVisualisationMode(NorthPanelVisualisationMode currentVisualisationMode) {
      if (this.currentVisualisationMode != currentVisualisationMode) {
         this.settings.setLastVisualizationMode(currentVisualisationMode.name());
         this.currentVisualisationMode = currentVisualisationMode;
         this.northPanelParts.forEach(northPanelPart -> northPanelPart.switchVisualisationMode(currentVisualisationMode));
      }
   }

   public void repaintNorthPanel() {
      this.northPanelParts.forEach(Component::repaint);
   }

   public void saveVisualState() {
      if (this.myTree != null) {
         if (ExpansionSave.allowed(this.settings.getUserId())) {
            this.myTree.saveExpandPath();
         }
      }
   }

   public void forgetMyTree() {
      this.myTree = null;
   }

   public void registerPanelContainer(PanelContainer panelContainer) {
      this.panelContainer = panelContainer;
   }

   public PanelContainer getPanelContainer() {
      return this.panelContainer;
   }

   public void repaintToggleDayNightContainer() {
      this.pluginRegistry.getToggleDayNightContainerList().forEach(ToggleDayNightButton::revalidateSettings);
   }

   public void repaintUserAvatar() {
      Icon smallAvatar = IconUtil.createImageIcon(PluginImageUtil.getUserAvatar());
      Icon bigAvatar = IconUtil.createImageIcon(PluginImageUtil.getUserBigAvatar());
      ApplicationManager.getApplication().invokeLater(() -> {
         this.pluginRegistry.getUserAvatarLabels().forEach(jLabel -> jLabel.setIcon(smallAvatar));
         this.pluginRegistry.getUserBigAvatarLabels().forEach(jLabel -> jLabel.setIcon(bigAvatar));
      }, PluginUnload.EXPIRED);
   }

   private void republishCourse2026Folders() {
      try {
         TaskDispatcher dispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
         PluginProjectService projects = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
         Course2026Folders.republish(dispatcher.getTaskTree(), dispatcher.getStatusIndex(), projects.getSourceFilesPath().toString(), () -> {
            for (Project project : ProjectManager.getInstance().getOpenProjects()) {
               if (!project.isDisposed() && projects.isCurrentProjectEqualToNeeded(project)) {
                  ProjectView.getInstance(project).refresh();
               }
            }
         });
      } catch (Exception failure) {
         Failures.logUnlessCancelled(
            ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger(),
            "Cannot label the levelNN folders of a 2026 course in the Project view",
            failure
         );
      }
   }

   static <T> boolean ifBuilt(T part, Consumer<? super T> action) {
      if (part == null) {
         return false;
      }

      action.accept(part);
      return true;
   }
}
