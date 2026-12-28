package com.homework.plugin.toolwindow;

import com.homework.plugin.panel.PanelContainer;
import com.homework.plugin.panel.SwingConditionPanel;
import com.homework.plugin.panel.SwingStyleCheckPanel;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.PluginToolWindowManager;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.UIRepaintService;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import com.intellij.ui.content.ContentManager;
import java.util.List;
import org.jetbrains.annotations.NotNull;

public class ConditionToolWindowFactory implements ToolWindowFactory, DumbAware {
   private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   private final PluginProjectService pluginProjectService = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
   private final TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);

   public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
      SwingConditionPanel swingConditionPanel = new SwingConditionPanel(this.taskDispatcher.getCurrentTask());
      JBScrollPane conditionContainer = new JBScrollPane(swingConditionPanel);
      this.repaintService.registerConditionPanel(swingConditionPanel);
      SwingStyleCheckPanel styleCheckPanel = new SwingStyleCheckPanel(this.taskDispatcher.getCurrentTask());
      JBScrollPane styleCheckContainer = new JBScrollPane(styleCheckPanel);
      this.repaintService.registerStyleCheckPanel(styleCheckPanel);
      PanelContainer panelContainer = new PanelContainer(conditionContainer, styleCheckContainer);
      this.repaintService.registerPanelContainer(panelContainer);
      Content content = ContentFactory.getInstance().createContent(panelContainer, "", true);
      ContentManager contentManager = toolWindow.getContentManager();
      contentManager.addContent(content);
      toolWindow.setTitleActions(List.of(new CopyConditionAction(swingConditionPanel::getTask), new SaveConditionAction(swingConditionPanel::getTask)));
      PropertiesComponent memory = PropertiesComponent.getInstance(project);
      if (ConditionPlacement.unsplits(memory.getBoolean("javarush.plugin.condition.movedUp.v1", false), toolWindow.isSplitMode())) {
         toolWindow.setSplitMode(false, null);
      }

      memory.setValue("javarush.plugin.condition.movedUp.v1", true);
      ToolWindowsListener.conditionToolWindowReady = true;
      if (this.taskDispatcher.getCurrentTask() == null) {
         PluginToolWindowManager.getInstance().hideConditionToolWindow(project);
      }
   }

   public void init(@NotNull ToolWindow toolWindow) {
      toolWindow.getComponent();
      ToolWindowFactory.super.init(toolWindow);
      toolWindow.setStripeTitle(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("condition"));
   }

   public boolean shouldBeAvailable(@NotNull Project project) {
      return this.pluginProjectService.isCurrentProjectEqualToNeeded(project);
   }
}
