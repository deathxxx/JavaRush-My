package com.homework.plugin.visualtree;

import com.homework.plugin.client.ServerEnum;
import com.homework.plugin.client.dto.PremiumRequired;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.PanelClick;
import com.homework.plugin.service.FilterService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.UserSettingsService;
import com.homework.plugin.task.Course2026Modules;
import com.homework.plugin.task.CourseSearchScope;
import com.homework.plugin.task.CourseStatusIndex;
import com.homework.plugin.task.Quest;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskStatus;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.task.TreeNodeVisibility;
import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.TeacherImages;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import com.intellij.ui.JBColor;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionAdapter;
import java.util.Enumeration;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JPanel;
import javax.swing.JTree;
import javax.swing.ToolTipManager;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.plaf.TreeUI;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class MyTree extends JTree {
   private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private static final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final Project project;
   private TaskTree taskTree;
   private DefaultMutableTreeNode rootNode;
   private final MyTree.TaskSelectListener taskSelectListener = new MyTree.TaskSelectListener();
   private final FilterService filterService;
   private final TaskDispatcher taskDispatcher;
   private final TreeExpansionUtil expansionUtil;
   private final TaskCardCache cardCache = new TaskCardCache();
   private final LevelTasksLoader levelTasksLoader;
   private final AutoExpansion<AutoExpansion.Place> autoExpansion = new AutoExpansion<>();

   public MyTree(TaskTree taskTree, Project project) {
      this.taskTree = taskTree;
      this.project = project;
      this.filterService = (FilterService)ApplicationManager.getApplication().getService(FilterService.class);
      this.taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
      this.rootNode = this.createRootNode(taskTree, project);
      ((DefaultTreeModel)this.getModel()).setRoot(this.rootNode);
      this.addMouseListener(this.taskSelectListener);
      this.addFocusListener(new FocusAdapter() {
         @Override
         public void focusGained(FocusEvent e) {
            MyTree.this.repaint();
         }

         @Override
         public void focusLost(FocusEvent e) {
            MyTree.this.repaint();
         }
      });
      this.addKeyListener(new KeyAdapter() {
         @Override
         public void keyPressed(KeyEvent e) {
            if (e.getKeyCode() == 10 || e.getKeyCode() == 32) {
               int held = 896;
               if ((e.getModifiersEx() & held) == 0) {
                  TreePath selected = MyTree.this.getSelectionPath();
                  if (selected != null && selected.getLastPathComponent() instanceof TaskTreeNode node) {
                     e.consume();
                     MyTree.this.taskSelectListener.activate(node.getTask());
                  }
               }
            }
         }
      });
      this.levelTasksLoader = new LevelTasksLoader(project, this);
      this.addTreeExpansionListener(new TreeExpansionListener() {
         @Override
         public void treeExpanded(TreeExpansionEvent event) {
            MyTree.this.onNodeExpanded(event.getPath());
         }

         @Override
         public void treeCollapsed(TreeExpansionEvent event) {
         }
      });
      this.setShowsRootHandles(true);
      this.expansionUtil = new TreeExpansionUtil(this);
      this.setBackground(PluginColorUtil.TASK_TREE_BG);
      ToolTipManager.sharedInstance().registerComponent(this);
      this.addMouseMotionListener(new MouseMotionAdapter() {
         @Override
         public void mouseMoved(MouseEvent event) {
            try {
               MyTree.this.updateCursor(MyTree.this.taskUnder(event));
            } catch (Throwable failure) {
               if (failure instanceof Error error) {
                  throw error;
               }
            }
         }
      });
      Task current = this.taskDispatcher.getCurrentTask();
      if (current != null) {
         ApplicationManager.getApplication().invokeLater(() -> {
            if (current == this.taskDispatcher.getCurrentTask()) {
               this.revealTask(current.getKey(), current);
            }
         }, PluginUnload.EXPIRED);
      } else {
         ApplicationManager.getApplication().invokeLater(() -> {
            if (this.taskDispatcher.peekCurrentTask() == null && AutoExpansion.mayExpandFirst(this.expandedLevelCount())) {
               this.expandLevelToWorkOn();
            }
         }, PluginUnload.EXPIRED);
      }
   }

   private void expandLevelToWorkOn() {
      AutoExpansion.Place place = AutoExpansion.choose(this.taskTree, this.statusIndex()).place();
      LevelTreeNode node = this.levelNodeOf(place);
      if (node != null) {
         TreePath path = new TreePath(node.getPath());
         boolean opensQuest = !this.isExpanded(path.getParentPath());
         this.expandPath(path);
         this.scrollPathToVisible(path);
         this.autoExpansion.expanded(place, opensQuest);
      }
   }

   public void reconsiderAutoExpansion() {
      if (this.autoExpansion.level() != null && this.taskDispatcher.peekCurrentTask() == null) {
         AutoExpansion.Choice choice = AutoExpansion.choose(this.taskTree, this.statusIndex());
         LevelTreeNode ours = this.levelNodeOf(this.autoExpansion.level());
         AutoExpansion.Place toCollapse = this.autoExpansion
            .toReplace(
               this.levelNodeOf(choice.place()) == null ? null : choice.place(),
               choice.knowledge(),
               this.expandedLevelCount(),
               ours != null && this.isExpanded(new TreePath(ours.getPath()))
            );
         if (toCollapse != null) {
            TreePath oursPath = new TreePath(ours.getPath());
            this.collapsePath(oursPath);
            LevelTreeNode next = this.levelNodeOf(choice.place());
            if (this.autoExpansion.collapsesQuest(next != null && next.getParent() == ours.getParent())) {
               this.collapsePath(oursPath.getParentPath());
            }

            this.expandLevelToWorkOn();
         }
      }
   }

   private LevelTreeNode autoExpandedNode() {
      return this.levelNodeOf(this.autoExpansion.level());
   }

   private int expandedLevelCount() {
      if (this.getModel().getRoot() instanceof DefaultMutableTreeNode root) {
         int var6 = 0;
         Enumeration nodes = root.depthFirstEnumeration();

         while (nodes.hasMoreElements()) {
            if (nodes.nextElement() instanceof LevelTreeNode levelNode && this.isExpanded(new TreePath(levelNode.getPath()))) {
               var6++;
            }
         }

         return var6;
      } else {
         return 0;
      }
   }

   private LevelTreeNode levelNodeOf(AutoExpansion.Place place) {
      return place == null ? null : this.levelNodeOf(place.questIn(this.taskTree), place.level());
   }

   private LevelTreeNode levelNodeOf(Quest quest, Integer number) {
      if (quest != null && number != null && this.getModel().getRoot() instanceof DefaultMutableTreeNode root) {
         Enumeration var8 = root.depthFirstEnumeration();

         while (var8.hasMoreElements()) {
            if (var8.nextElement() instanceof LevelTreeNode levelNode
               && levelNode.getTaskLevel() != null
               && levelNode.getTaskLevel().getIdentifier() != null
               && levelNode.getTaskLevel().getIdentifier() == number
               && levelNode.getParent() instanceof QuestTreeNode questNode
               && questNode.getQuest() == quest) {
               return levelNode;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   @Override
   public String getToolTipText(MouseEvent event) {
      try {
         Task task = this.taskUnder(event);
         if (task == null) {
            return this.moduleTooltipUnder(event);
         }

         String darkMatterHint;
         try {
            darkMatterHint = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("profile.dark.matter");
         } catch (Throwable missing) {
            darkMatterHint = null;
         }

         return TaskTooltip.textFor(task.getTitle(), task.getQuestTitle(), task.getLevel(), task.getLesson(), task.getReward(), darkMatterHint);
      } catch (Throwable failure) {
         return null;
      }
   }

   private Task taskUnder(MouseEvent event) {
      TreePath path = this.getPathForLocation(event.getX(), event.getY());
      return path != null && path.getLastPathComponent() instanceof TaskTreeNode node ? node.getTask() : null;
   }

   private String moduleTooltipUnder(MouseEvent event) {
      TreePath path = this.getPathForLocation(event.getX(), event.getY());
      return path != null && path.getLastPathComponent() instanceof QuestTreeNode node ? TaskTooltip.forModule(node.toString(), node.getDisplayText()) : null;
   }

   private void updateCursor(Task task) {
      boolean showPreview = ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class))
         .getUserSettings()
         .isShowTaskPreview();
      Task current = this.taskDispatcher.getCurrentTask();
      boolean alreadyOpen = task != null && current != null && task.getKey() != null && task.getKey().equals(current.getKey());
      boolean clickable = task != null
         && TaskCardClick.looksClickable(
            ServerEnum.orDefault(task.getTaskStatus(), TaskStatus.UNKNOWN),
            PremiumRequired.isTaskLocked(task.getPremiumRequired()),
            true,
            showPreview,
            alreadyOpen
         );
      if (clickable) {
         if (this.getCursor().getType() != 12) {
            this.setCursor(Cursor.getPredefinedCursor(12));
         }
      } else {
         if (this.isCursorSet()) {
            this.setCursor(null);
         }
      }
   }

   private void onNodeExpanded(TreePath path) {
      if (path != null && this.levelTasksLoader != null) {
         if (path.getLastPathComponent() instanceof LevelTreeNode levelNode) {
            if ((path.getParentPath() == null ? null : path.getParentPath().getLastPathComponent()) instanceof QuestTreeNode questNode) {
               this.levelTasksLoader.onLevelExpanded(levelNode, questNode);
            }
         }
      }
   }

   private static <T> Supplier<T> memoize(final Supplier<T> source) {
      return new Supplier<T>() {
         private Object value;
         private boolean computed;

         @Override
         public T get() {
            if (!this.computed) {
               this.value = source.get();
               this.computed = true;
            }

            return (T)this.value;
         }
      };
   }

   public void saveExpandPath() {
      LevelTreeNode auto = this.autoExpandedNode();
      TreePath skip = auto == null ? null : new TreePath(auto.getPath());
      settings.setExpansionState(this.expansionUtil.getExpansionState(skip));
   }

   public void loadExpandPath() {
      try {
         this.expansionUtil.setExpansionState(settings.getExpansionState());
      } catch (RuntimeException e) {
         LOG.log(Level.WARNING, "Cannot restore expanded nodes, the tree stays collapsed", e);
      }
   }

   private DefaultMutableTreeNode createRootNode(TaskTree taskTree, Project project) {
      MyTreeRoot result = new MyTreeRoot("root", true, "MyRoot");
      String searchQuery = this.filterService.getSearchQuery();
      boolean course2026 = Course2026Modules.appliesTo(taskTree, this.statusIndex());
      Course2026Modules modules = course2026 ? Course2026Modules.match(taskTree, this.statusIndex()) : null;
      TreeNodeVisibility.questsOf(taskTree)
         .forEach(
            quest -> {
               QuestTreeNode questNode = new QuestTreeNode(project, quest);
               Course2026Modules.Module module = modules == null ? null : modules.moduleOf(quest);
               Course2026Modules.Progress moduleProgress = Course2026Modules.moduleProgress(module, this.statusIndex());
               questNode.setModuleProgress(moduleProgress.done(), moduleProgress.total());
               String questPrefix = TreeNodeVisibility.questPrefixOf(quest, taskTree, this.statusIndex());
               Supplier<Set<Integer>> matchingLevels = memoize(() -> this.statusIndex().levelsMatching(questPrefix, searchQuery));
               Supplier<Set<Integer>> hiddenByFilters = memoize(
                  () -> TreeNodeVisibility.levelsHiddenByFilters(questPrefix, this.filterService.getActiveFilters(), this.statusIndex())
               );
               TreeNodeVisibility.levelsOf(quest)
                  .forEach(
                     level -> {
                        LevelTreeNode levelNode = new LevelTreeNode(project, level);
                        if (this.statusIndex().canShowProgress(questPrefix) && level.getIdentifier() != null) {
                           int levelNumber = level.getIdentifier();
                           levelNode.setProgress(
                              this.statusIndex().solvedOnLevel(questPrefix, levelNumber), this.statusIndex().totalOnLevel(questPrefix, levelNumber)
                           );
                        }

                        levelNode.setLocked(LevelLock.of(this.statusIndex(), questPrefix, module, level.getIdentifier(), course2026, level.getSkeletonStatus()));
                        TreeNodeVisibility.tasksOf(level).forEach(task -> {
                           if (this.filterService.isTaskSuitFilter(task)) {
                              levelNode.add(new TaskTreeNode(project, task, this::cardFor));
                           }
                        });
                        boolean tasksLoaded = TreeNodeVisibility.tasksLoaded(level);
                        boolean hiddenByFilter = !tasksLoaded && level.getIdentifier() != null && hiddenByFilters.get().contains(level.getIdentifier());
                        boolean hiddenBySearch = !tasksLoaded
                           && level.getIdentifier() != null
                           && !CourseSearchScope.showUnloadedLevel(questPrefix, level.getIdentifier(), searchQuery, this.statusIndex(), matchingLevels.get());
                        if (TreeNodeVisibility.showLevelNode(tasksLoaded, levelNode.getChildCount(), hiddenByFilter, hiddenBySearch)) {
                           questNode.add(levelNode);
                        }
                     }
                  );
               if (TreeNodeVisibility.showNode(TreeNodeVisibility.levelsLoaded(quest), questNode.getChildCount())) {
                  result.add(questNode);
               }
            }
         );
      this.addEmptyStateIfNeeded(result, searchQuery);
      return result;
   }

   private void addEmptyStateIfNeeded(MyTreeRoot root, String searchQuery) {
      if (root.getChildCount() <= 0) {
         boolean narrowingFilters = !this.filterService.getActiveFilters().isEmpty() && !this.filterService.contains(TaskTree.Filter.ALL);
         EmptyTreeMessage.Reason reason = EmptyTreeMessage.reasonFor(narrowingFilters, searchQuery);
         String key = EmptyTreeMessage.messageKey(reason);
         if (key != null) {
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            String text = EmptyTreeMessage.needsQuery(reason) ? String.format(localizer.getString(key), searchQuery) : localizer.getString(key);
            root.add(new EmptyStateNode(text, localizer.getString("tasks.empty.hint")));
         }
      }
   }

   private CourseStatusIndex statusIndex() {
      return ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).getStatusIndex();
   }

   JPanel cardFor(Task task) {
      TaskCardLook look = TaskCardLook.of(task, TeacherImages.facesGeneration(), JBColor.isBright());
      return this.cardCache.get(look, ignored -> new TaskCardBuilder().getTaskCard(task));
   }

   public int refreshLevelLabels() {
      if (!(this.getModel().getRoot() instanceof DefaultMutableTreeNode root)) {
         return 0;
      } else {
         int var16 = 0;
         boolean course2026 = Course2026Modules.appliesTo(this.taskTree, this.statusIndex());
         Course2026Modules modules = course2026 ? Course2026Modules.match(this.taskTree, this.statusIndex()) : null;

         for (int q = 0; q < root.getChildCount(); q++) {
            if (root.getChildAt(q) instanceof QuestTreeNode questNode) {
               Course2026Modules.Module module = modules == null ? null : modules.moduleOf(questNode.getQuest());
               Course2026Modules.Progress moduleProgress = Course2026Modules.moduleProgress(module, this.statusIndex());
               if (LevelNodeLabel.relabel(questNode::getDisplayText, () -> questNode.setModuleProgress(moduleProgress.done(), moduleProgress.total()))) {
                  ((DefaultTreeModel)this.getModel()).nodeChanged(questNode);
                  var16++;
               }

               String questPrefix = TreeNodeVisibility.questPrefixOf(questNode.getQuest(), this.taskTree, this.statusIndex());
               boolean questKnown = questPrefix != null;
               boolean showProgress = questKnown && this.statusIndex().canShowProgress(questPrefix);

               for (int l = 0; l < questNode.getChildCount(); l++) {
                  if (questNode.getChildAt(l) instanceof LevelTreeNode levelNode
                     && levelNode.getTaskLevel() != null
                     && levelNode.getTaskLevel().getIdentifier() != null) {
                     int levelNumber = levelNode.getTaskLevel().getIdentifier();
                     String before = levelNode.getDisplayText();
                     levelNode.setProgress(
                        showProgress ? this.statusIndex().solvedOnLevel(questPrefix, levelNumber) : 0,
                        showProgress ? this.statusIndex().totalOnLevel(questPrefix, levelNumber) : 0
                     );
                     levelNode.setLocked(
                        LevelLock.of(this.statusIndex(), questPrefix, module, levelNumber, course2026, levelNode.getTaskLevel().getSkeletonStatus())
                     );
                     if (!before.equals(levelNode.getDisplayText())) {
                        ((DefaultTreeModel)this.getModel()).nodeChanged(levelNode);
                        var16++;
                     }
                  }
               }
            }
         }

         return var16;
      }
   }

   public void refreshRoot() {
      this.expansionUtil.freezeExpansionState();
      this.rootNode = this.createRootNode(this.taskTree, this.project);
      ((DefaultTreeModel)this.getModel()).setRoot(this.rootNode);
      this.expansionUtil.unfreezeExpansionState();
   }

   public TaskTree getTaskTree() {
      return this.taskTree;
   }

   public void setTaskTree(TaskTree taskTree) {
      this.taskTree = taskTree;
      this.levelTasksLoader.forgetRequested();
      this.cardCache.forgetAll();
   }

   @Override
   public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
      return 22;
   }

   @Override
   public void setUI(TreeUI ui) {
      if (ui instanceof MyTreeUI) {
         super.setUI(ui);
      }
   }

   public void revealTask(String taskKey) {
      this.revealTask(taskKey, null);
   }

   public void revealTask(String taskKey, Task task) {
      if (taskKey != null && this.getModel().getRoot() instanceof DefaultMutableTreeNode root) {
         Enumeration var8 = root.depthFirstEnumeration();

         while (var8.hasMoreElements()) {
            if (var8.nextElement() instanceof TaskTreeNode taskNode && taskNode.getTask() != null && taskKey.equals(taskNode.getTask().getKey())) {
               TreePath path = new TreePath(taskNode.getPath());
               this.expandPath(path.getParentPath());
               this.setSelectionPath(path);
               this.scrollPathToVisible(path);
               return;
            }
         }

         if (task != null && TreeNodeVisibility.questsWithoutGames(this.taskTree).size() == 1) {
            var8 = root.depthFirstEnumeration();

            while (var8.hasMoreElements()) {
               if (var8.nextElement() instanceof LevelTreeNode levelNode
                  && levelNode.getTaskLevel() != null
                  && levelNode.getTaskLevel().getIdentifier() != null
                  && levelNode.getTaskLevel().getIdentifier() == task.getLevel()) {
                  TreePath path = new TreePath(levelNode.getPath());
                  this.expandPath(path);
                  this.scrollPathToVisible(path);
                  return;
               }
            }
         }
      }
   }

   @Override
   public void setBackground(Color bg) {
      super.setBackground(PluginColorUtil.TASK_TREE_BG);
   }

   @Override
   protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      if (this.hasFocus()) {
         int row = this.getLeadSelectionRow();
         if (row >= 0) {
            TreePath path = this.getPathForRow(row);
            if (path != null && path.getLastPathComponent() instanceof TaskTreeNode) {
               Rectangle bounds = this.getRowBounds(row);
               if (bounds != null) {
                  Graphics2D g2 = (Graphics2D)g.create();

                  try {
                     g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                     g2.setColor(PluginColorUtil.DIALOG_BUTTON);
                     g2.setStroke(new BasicStroke(1.5F, 0, 1, 1.0F, new float[]{4.0F, 3.0F}, 0.0F));
                     int inset = TaskCardBuilder.getCardVerticalInset();
                     g2.drawRoundRect(bounds.x, bounds.y + inset, CardWidth.bodyOf(bounds.width) - 1, bounds.height - 2 * inset - 1, 18, 18);
                  } finally {
                     g2.dispose();
                  }
               }
            }
         }
      }
   }

   private class TaskSelectListener implements MouseListener {
      @Override
      public void mouseClicked(MouseEvent e) {
      }

      @Override
      public void mousePressed(MouseEvent e) {
         if (PanelClick.isActivating(e.getButton(), e.isPopupTrigger())) {
            TaskTreeNode taskTreeNode = this.getTaskTreeNode(e);
            if (!Objects.isNull(taskTreeNode)) {
               this.activate(taskTreeNode.getTask());
            }
         }
      }

      void activate(Task task) {
         if (task != null) {
            TaskStatus taskStatus = ServerEnum.orDefault(task.getTaskStatus(), TaskStatus.UNKNOWN);
            boolean showPreview = ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class))
               .getUserSettings()
               .isShowTaskPreview();
            TaskCardClick.Action action = TaskCardClick.decide(
               taskStatus, PremiumRequired.isTaskLocked(task.getPremiumRequired()), true, showPreview, task.getKey()
            );
            if (action == TaskCardClick.Action.SHOW_PREVIEW) {
               MyTree.this.taskDispatcher.taskConditionSelected(task);
            } else if (action == TaskCardClick.Action.OPEN_DIRECTLY) {
               Task current = MyTree.this.taskDispatcher.getCurrentTask();
               if (current != null && task.getKey() != null && task.getKey().equals(current.getKey())) {
                  return;
               }

               MyTree.this.taskDispatcher.openTaskDirectly(task);
            } else {
               TaskAccessDialogs.show(action, task);
            }
         }
      }

      @Override
      public void mouseReleased(MouseEvent e) {
      }

      @Override
      public void mouseEntered(MouseEvent e) {
      }

      @Override
      public void mouseExited(MouseEvent e) {
      }

      private TaskTreeNode getTaskTreeNode(MouseEvent e) {
         TreePath selPath = MyTree.this.getPathForLocation(e.getX(), e.getY());
         if (Objects.isNull(selPath)) {
            return null;
         }

         Object clickedObject = selPath.getLastPathComponent();
         return clickedObject instanceof TaskTreeNode ? (TaskTreeNode)clickedObject : null;
      }
   }
}
