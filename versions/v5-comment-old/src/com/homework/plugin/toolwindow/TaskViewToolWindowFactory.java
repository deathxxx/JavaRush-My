package com.homework.plugin.toolwindow;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.AuthenticationService;
import com.homework.plugin.service.FilterService;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginToolWindowManager;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.synchronizer.SynchronizeManager;
import com.homework.plugin.task.CourseSearchScope;
import com.homework.plugin.task.CourseSkeletonLoader;
import com.homework.plugin.task.LazyTreeMode;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskListTruncation;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.task.TaskTrees;
import com.homework.plugin.toolwindow.filestree.TaskFilesTree;
import com.homework.plugin.toolwindow.filter.TaskFilterChips;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.BusyFlag;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.VfsLookup;
import com.homework.plugin.visualtree.MyTree;
import com.homework.plugin.visualtree.MyTreeCellRenderer;
import com.homework.plugin.visualtree.MyTreeUI;
import com.intellij.icons.AllIcons.Actions;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.DocumentAdapter;
import com.intellij.ui.InplaceButton;
import com.intellij.ui.SearchTextField;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import com.intellij.ui.content.ContentManager;
import com.intellij.util.ui.UIUtil;
import com.intellij.util.ui.JBUI.Borders;
import com.intellij.util.ui.JBUI.Fonts;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.nio.file.Paths;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import org.jetbrains.annotations.NotNull;

public class TaskViewToolWindowFactory implements ToolWindowFactory, DumbAware {
   private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   private final PluginProjectService pluginProjectService = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
   private final TaskDispatcher taskDispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
   private final AuthenticationService authenticationService = (AuthenticationService)ApplicationManager.getApplication()
      .getService(AuthenticationService.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private final BusyFlag treeRequest = new BusyFlag();
   private static final int SEARCH_DELAY_MILLIS = 300;

   public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
      JSplitPane contentPane = new JSplitPane(0);
      contentPane.add(this.createTreeViewPane(project));
      contentPane.add(this.createTaskFilesPane(project));
      contentPane.setDividerSize(1);
      contentPane.setBorder(Borders.empty());
      contentPane.addComponentListener(new ComponentAdapter() {
         @Override
         public void componentResized(ComponentEvent e) {
            ((JSplitPane)e.getComponent()).setDividerLocation(0.8);
         }

         @Override
         public void componentShown(ComponentEvent e) {
            ((JSplitPane)e.getComponent()).setDividerLocation(0.8);
         }
      });
      PluginToolWindowManager.getInstance().registerTasksViewSplitPane(project, contentPane, toolWindow.getDisposable());
      Content testContent = ContentFactory.getInstance().createContent(contentPane, "", true);
      ContentManager contentManager = toolWindow.getContentManager();
      contentManager.addContent(testContent);
      contentManager.setSelectedContent(testContent, true, true);
      this.repaintService.registerTaskToolWindow(toolWindow);
      toolWindow.setSplitMode(false, null);
      ToolWindowsListener.tasksToolWindowReady = true;

      try {
         this.repaintService.restoreTaskViewToolWindowsWidth();
      } catch (Exception var7) {
      }
   }

   public void init(@NotNull ToolWindow toolWindow) {
      toolWindow.getComponent();
      super.init(toolWindow);
      toolWindow.setStripeTitle(((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("toolwindow.tasks"));
   }

   public boolean shouldBeAvailable(@NotNull Project project) {
      return this.pluginProjectService.isCurrentProjectEqualToNeeded(project);
   }

   private TaskTree getTaskTreeFromServer() {
      if (LazyTreeMode.isEnabled()) {
         TaskTree skeleton = CourseSkeletonLoader.load();
         if (TaskTrees.hasLevels(skeleton)) {
            return skeleton;
         }

         this.LOG.log(Level.WARNING, "Course skeleton is empty, falling back to the full tree");
      }

      PluginHttpClient client = PluginHttpClient.getInstance();
      List<TaskInfo> taskMap = client.getTaskMap();
      TaskTree taskTree;
      if (Objects.isNull(taskMap)) {
         taskTree = new TaskTree();
      } else {
         this.LOG.log(Level.INFO, "Task map received from server. " + taskMap.size() + " tasks.");
         this.warnIfTruncated(taskMap.size());
         taskTree = new TaskTree(taskMap);
      }

      return taskTree;
   }

   private void warnIfTruncated(int taskCount) {
      if (TaskListTruncation.looksTruncated(taskCount)) {
         try {
            this.LOG.log(Level.WARNING, "Task list size equals the server limit of 1000; the course may be truncated");
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            String product = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
               .getProperty("product.title");
            PluginNotifications.inform(product, String.format(localizer.getString("tasks.truncated"), 1000));
         } catch (Exception e) {
            this.LOG.log(Level.WARNING, "Cannot tell the student that the course may be truncated", e);
         }
      }
   }

   private JComponent createTreeViewPane(Project project) {
      JBScrollPane scrollPane = new JBScrollPane();
      LocalizationService placeholderText = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      this.showPlaceholder(
         scrollPane,
         placeholderText,
         this.authenticationService.isAuthenticated() ? TaskPanePlaceholder.State.LOADING : TaskPanePlaceholder.State.NOT_LOGGED_IN
      );
      scrollPane.setBorder(Borders.empty());
      scrollPane.setHorizontalScrollBarPolicy(31);
      Runnable[] askForTreeAgain = new Runnable[1];
      Runnable createTreeFunction = () -> {
         boolean cameFromServer = this.taskDispatcher.taskTreeCameFromServer();
         TaskTree saved = this.taskDispatcher.getTaskTree();
         if (TaskTrees.fitsPane(saved, LazyTreeMode.isEnabled(), cameFromServer)) {
            this.showTree(scrollPane, saved, project);
            this.taskDispatcher.openSharedTaskIfAny(saved);
            SynchronizeManager.getInstance().synchronizeTasks();
         } else {
            if (saved != null) {
               this.LOG
                  .log(Level.INFO, "Saved task tree does not fit the current mode (lazy=" + LazyTreeMode.isEnabled() + "); asking the server for a new one");
            }

            long treeTicket = this.treeRequest.tryAcquire();
            if (treeTicket != 0L) {
               this.showPlaceholder(scrollPane, placeholderText, TaskPanePlaceholder.State.LOADING);
               long bornAt = this.taskDispatcher.sessionGeneration();
               boolean handedOverToThread = false;

               try {
                  ApplicationManager.getApplication().executeOnPooledThread(() -> {
                     TaskTree fromServer;
                     try {
                        fromServer = this.getTaskTreeFromServer();
                     } catch (Throwable t) {
                        this.treeRequest.release(treeTicket);
                        throw t;
                     }

                     ApplicationManager.getApplication().invokeLater(() -> {
                        try {
                           if (this.taskDispatcher.treeIsStillWanted(bornAt)) {
                              if (TaskTrees.isUsable(fromServer)) {
                                 this.taskDispatcher.setTaskTree(fromServer);
                              } else {
                                 this.LOG.log(Level.WARNING, "Task tree from server has no tasks; it is not remembered");
                              }

                              if (TaskTrees.isUsable(fromServer)) {
                                 this.showTree(scrollPane, fromServer, project);
                              } else {
                                 this.showPlaceholder(scrollPane, placeholderText, TaskPanePlaceholder.State.FAILED);
                              }

                              this.taskDispatcher.openSharedTaskIfAny(fromServer);
                              SynchronizeManager.getInstance().synchronizeTasks();
                              return;
                           }

                           this.LOG.log(Level.INFO, "Task tree answer was born on a dead session (generation " + bornAt + "); dropped, asking again");
                           this.treeRequest.release(treeTicket);
                           if (this.authenticationService.isAuthenticated()) {
                              askForTreeAgain[0].run();
                              return;
                           }

                           this.LOG.log(Level.INFO, "Not asking for the tree again: the student is logged out");
                        } finally {
                           this.treeRequest.release(treeTicket);
                        }
                     }, PluginUnload.EXPIRED);
                  });
                  handedOverToThread = true;
               } finally {
                  if (!handedOverToThread) {
                     this.LOG.log(Level.SEVERE, "Task tree request did not start; the flag is released");
                     this.treeRequest.release(treeTicket);
                  }
               }
            }
         }
      };
      askForTreeAgain[0] = createTreeFunction;
      AuthenticationService.AuthenticationListener onLogin = createTreeFunction::run;
      this.authenticationService.addAuthenticationListener(onLogin);
      this.repaintService.registerTaskPaneRebuilder(createTreeFunction);

      try {
         Disposer.register(project, () -> this.repaintService.removeTaskPaneRebuilder(createTreeFunction));
      } catch (Throwable t) {
         this.LOG.log(Level.WARNING, "Cannot bind the task pane rebuilder to the project lifetime", t);
      }

      try {
         Disposer.register(project, () -> this.authenticationService.removeAuthenticationListener(onLogin));
      } catch (Throwable t) {
         this.LOG.log(Level.WARNING, "Cannot bind the login listener to the project lifetime", t);
      }

      if (this.authenticationService.isAuthenticated()) {
         createTreeFunction.run();
      }

      JPanel treeViewPane = new JPanel(new BorderLayout());
      treeViewPane.add(this.createTreeHeader(), "North");
      treeViewPane.add(scrollPane, "Center");
      return treeViewPane;
   }

   private JComponent createTreeHeader() {
      JPanel searchRow = new JPanel(new BorderLayout());
      searchRow.setOpaque(false);
      searchRow.add(this.createSearchField(), "Center");
      JPanel buttonBox = new JPanel(new GridBagLayout());
      buttonBox.setOpaque(false);
      buttonBox.setBorder(Borders.empty(0, 4));
      buttonBox.add(this.createRefreshButton());
      searchRow.add(buttonBox, "East");
      JPanel header = new JPanel(new BorderLayout());
      header.setOpaque(false);
      header.add(searchRow, "North");
      header.add(new TaskFilterChips(), "South");
      return header;
   }

   private JComponent createRefreshButton() {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      InplaceButton[] holder = new InplaceButton[1];
      InplaceButton button = new InplaceButton(localizer.getString("tasks.refresh.tooltip"), Actions.Refresh, event -> this.refreshTasks(holder[0], localizer));
      holder[0] = button;
      return button;
   }

   private void refreshTasks(InplaceButton button, LocalizationService localizer) {
      SynchronizeManager manager = SynchronizeManager.getInstance();
      this.LOG.log(Level.INFO, "Refresh button pressed — synchronizing tasks");
      button.setActive(false);
      manager.synchronizeTasksManually(
         succeeded -> {
            button.setActive(true);
            if (succeeded) {
               PluginNotifications.expire("tasks.refresh");
            }

            if (!succeeded) {
               this.LOG.log(Level.INFO, "Refresh button: synchronization did not succeed");
               if (this.authenticationService.isAuthenticated()) {
                  PluginNotifications.warnOnce(
                     "tasks.refresh", localizer.getString("tasks.synchronization.failed.title"), localizer.getString("tasks.synchronization.failed")
                  );
               }
            }
         }
      );
   }

   private JComponent createSearchField() {
      SearchTextField searchField = new SearchTextField(false);
      LocalizationService localization = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      searchField.getTextEditor().getEmptyText().setText(localization.getString("tasks.search.hint"));
      JBLabel reachLabel = new JBLabel();
      reachLabel.setFont(Fonts.smallFont());
      reachLabel.setForeground(UIUtil.getContextHelpForeground());
      reachLabel.setBorder(Borders.empty(0, 6, 4, 6));
      reachLabel.setVisible(false);
      final Timer applyTimer = new Timer(300, event -> {
         String query = searchField.getText();
         ((FilterService)ApplicationManager.getApplication().getService(FilterService.class)).setSearchQuery(query);
         this.updateSearchReach(reachLabel, query, localization);
      });
      applyTimer.setRepeats(false);
      searchField.addDocumentListener(new DocumentAdapter() {
         protected void textChanged(@NotNull DocumentEvent event) {
            applyTimer.restart();
         }
      });
      JPanel panel = new JPanel(new BorderLayout());
      panel.setOpaque(false);
      panel.add(searchField, "Center");
      panel.add(reachLabel, "South");
      return panel;
   }

   private void updateSearchReach(JBLabel label, String query, LocalizationService localization) {
      CourseSearchScope.Reach reach = CourseSearchScope.reachOf(LazyTreeMode.isEnabled(), this.taskDispatcher.getStatusIndex());
      if (!CourseSearchScope.shouldWarnAboutReach(reach, query)) {
         label.setVisible(false);
      } else {
         String text = localization.getString(reach == CourseSearchScope.Reach.LOADED_ONLY ? "tasks.search.reach.loaded" : "tasks.search.reach.partial");
         label.setText("<html><body style='width: 100%'>" + HtmlSafeText.escape(text) + "</body></html>");
         label.setToolTipText(text);
         label.setVisible(true);
      }
   }

   private void showPlaceholder(JBScrollPane scrollPane, LocalizationService localizer, TaskPanePlaceholder.State state) {
      String text = localizer.getString(TaskPanePlaceholder.messageKey(state));
      ApplicationManager.getApplication().invokeLater(() -> {
         if (scrollPane.getViewport() == null || !(scrollPane.getViewport().getView() instanceof MyTree)) {
            scrollPane.setViewportView(TaskPanePlaceholder.of(text));
            if (state != TaskPanePlaceholder.State.LOADING) {
               this.taskDispatcher.taskTreeIsOnScreen(false);
            }
         }
      }, PluginUnload.EXPIRED);
   }

   private void showTree(JBScrollPane scrollPane, TaskTree taskTree, Project project) {
      MyTree tree = new MyTree(taskTree, project);
      this.repaintService.registerMyTree(tree);
      Disposer.register(project, () -> this.repaintService.removeMyTree(tree));
      tree.setRootVisible(false);
      tree.setUI(new MyTreeUI());
      tree.setCellRenderer(new MyTreeCellRenderer());
      scrollPane.setViewportView(tree);
      tree.loadExpandPath();
      this.taskDispatcher.taskTreeIsOnScreen(true);
   }

   private JComponent createTaskFilesPane(Project project) {
      JPanel panel = new JPanel(new BorderLayout());
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      JLabel titleLabel = new JLabel(localizer.getString("task.files.title"));
      Task currentTask = this.taskDispatcher.getCurrentTask();
      JComponent treeView;
      if (currentTask == null) {
         treeView = new JLabel(localizer.getString("task.not.selected"));
      } else {
         VirtualFile packageRootFile = VfsLookup.refreshAndFind(
            Paths.get(this.pluginProjectService.getSourceFilesPath().toString(), currentTask.getNormalizedKey().replaceAll("\\.", "/"))
         );
         if (packageRootFile == null) {
            treeView = new JLabel(localizer.getString("task.not.selected"));
         } else {
            TaskFilesTree taskFilesTree = new TaskFilesTree(project, packageRootFile);
            treeView = taskFilesTree;
            this.repaintService.registerTaskFilesTree(taskFilesTree);
         }
      }

      JBScrollPane scrollPane = new JBScrollPane(treeView);
      if (currentTask == null) {
         panel.setVisible(false);
      }

      this.repaintService.registerTaskFilesView(scrollPane);
      scrollPane.setBorder(Borders.empty());
      panel.setBorder(Borders.empty());
      panel.add(titleLabel, "First");
      panel.add(scrollPane, "Center");
      return panel;
   }
}
