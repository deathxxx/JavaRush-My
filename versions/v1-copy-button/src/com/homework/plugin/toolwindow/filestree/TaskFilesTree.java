package com.homework.plugin.toolwindow.filestree;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.toolwindow.filestree.popup.DirectoryClickPopupMenu;
import com.homework.plugin.toolwindow.filestree.popup.FileClickPopupMenu;
import com.homework.plugin.util.Failures;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.WriteIntentReadAction;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.fileTypes.FileTypeRegistry;
import com.intellij.openapi.fileTypes.INativeFileType;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.JBPopupMenu;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.ClickListener;
import com.intellij.ui.awt.RelativePoint;
import com.intellij.ui.treeStructure.Tree;
import java.awt.Rectangle;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;

public class TaskFilesTree extends Tree {
   private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private VirtualFile rootFile;
   private Project currentProject;

   public TaskFilesTree(final Project project, VirtualFile rootFile) {
      this.rootFile = rootFile;
      this.currentProject = project;
      this.setDragEnabled(true);
      TreeNode root = new DirectoryNode(rootFile, true, project);
      ((DefaultTreeModel)this.getModel()).setRoot(root);
      this.setCellRenderer(new TaskFileCellRenderer());
      this.addTreeSelectionListener(e -> {
         Object node = this.getLastSelectedPathComponent();
         if (!Objects.isNull(node)) {
            if (node instanceof FileNode) {
               openFile((FileNode)node, project, FileTreeClick.Gesture.SELECTION, 0);
            }
         }
      });
      (new ClickListener() {
            public boolean onClick(MouseEvent e, int clickCount) {
               Object node = TaskFilesTree.this.nodeAt(e.getX(), e.getY());
               FileTreeClick.Action action = FileTreeClick.decide(e.getButton(), TaskFilesTree.kindOf(node));
               TaskFilesTree.LOG
                  .log(
                     Level.INFO,
                     "Task files click: button="
                        + e.getButton()
                        + ", clicks="
                        + clickCount
                        + ", x="
                        + e.getX()
                        + ", y="
                        + e.getY()
                        + ", row="
                        + TaskFilesTree.this.rowAt(e.getX(), e.getY())
                        + ", node="
                        + TaskFilesTree.kindOf(node)
                        + ", action="
                        + action
                  );
               if (action == FileTreeClick.Action.OPEN_FILE) {
                  TaskFilesTree.openFile((FileNode)node, project, FileTreeClick.Gesture.CLICK, clickCount);
                  return true;
               } else {
                  return false;
               }
            }
         })
         .installOn(this, true);
      this.addMouseListener(
         new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
               this.showMenuIfPopupTrigger(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
               this.showMenuIfPopupTrigger(e);
            }

            private void showMenuIfPopupTrigger(MouseEvent e) {
               if (e.isPopupTrigger()) {
                  Object node = TaskFilesTree.this.nodeAt(e.getX(), e.getY());
                  FileTreeClick.Action action = FileTreeClick.decide(true, e.getButton(), TaskFilesTree.kindOf(node));
                  TaskFilesTree.LOG
                     .log(
                        Level.INFO,
                        "Task files popup: button="
                           + e.getButton()
                           + ", x="
                           + e.getX()
                           + ", y="
                           + e.getY()
                           + ", row="
                           + TaskFilesTree.this.rowAt(e.getX(), e.getY())
                           + ", node="
                           + TaskFilesTree.kindOf(node)
                           + ", action="
                           + action
                     );

                  try {
                     switch (action) {
                        case FILE_MENU:
                           JBPopupMenu.showAt(new RelativePoint(e), new FileClickPopupMenu((FileNode)node));
                           break;
                        case DIRECTORY_MENU:
                           JBPopupMenu.showAt(new RelativePoint(e), new DirectoryClickPopupMenu((DirectoryNode)node));
                     }
                  } catch (Exception failure) {
                     Failures.logUnlessCancelled(TaskFilesTree.LOG, "Cannot show the task files menu", failure);
                  }
               }
            }
         }
      );
      this.addKeyListener(new KeyAdapter() {
         @Override
         public void keyPressed(KeyEvent e) {
            if (e.getKeyCode() == 10 && e.getModifiersEx() == 0 && TaskFilesTree.this.getLastSelectedPathComponent() instanceof FileNode file) {
               TaskFilesTree.openFile(file, project, FileTreeClick.Gesture.ENTER, 0);
               e.consume();
            }
         }
      });
   }

   private Object nodeAt(int x, int y) {
      int row = this.rowAt(x, y);
      if (row < 0) {
         return null;
      }

      TreePath path = this.getPathForRow(row);
      return path == null ? null : path.getLastPathComponent();
   }

   private int rowAt(int x, int y) {
      int row = this.getClosestRowForLocation(x, y);
      if (row < 0) {
         return -1;
      }

      Rectangle bounds = this.getRowBounds(row);
      return bounds != null && FileTreeClick.hitsRow(y, bounds.y, bounds.height) ? row : -1;
   }

   private static FileTreeClick.Node kindOf(Object node) {
      if (node instanceof FileNode) {
         return FileTreeClick.Node.FILE;
      } else {
         return node instanceof DirectoryNode ? FileTreeClick.Node.DIRECTORY : FileTreeClick.Node.NONE;
      }
   }

   private static void openFile(FileNode fileNode, Project project, FileTreeClick.Gesture gesture, int clickCount) {
      VirtualFile file = fileNode.getVirtualFile();
      if (Objects.isNull(file)) {
         LOG.log(Level.WARNING, "Task file node has no virtual file: " + fileNode.getUserObject());
      } else {
         FileType type = FileTypeRegistry.getInstance().getFileTypeByFileName(file.getName());
         FileTreeClick.Open open = FileTreeClick.open(gesture, clickCount, type instanceof INativeFileType);
         if (open == FileTreeClick.Open.SYSTEM_APP) {
            INativeFileType nativeType = (INativeFileType)type;
            ApplicationManager.getApplication().executeOnPooledThread(() -> openInSystemApp(nativeType, project, file));
         } else if (open == FileTreeClick.Open.EDITOR) {
            try {
               WriteIntentReadAction.run(() -> {
                  file.refresh(false, true);
                  FileEditorManager.getInstance(project).openFile(file, true);
               });
            } catch (Exception failure) {
               Failures.logUnlessCancelled(LOG, "Cannot open task file " + file.getName(), failure);
            }
         }
      }
   }

   private static void openInSystemApp(INativeFileType type, Project project, VirtualFile file) {
      try {
         if (!type.openFileInAssociatedApplication(project, file)) {
            LOG.log(Level.INFO, "Task file was not opened by the system application: " + file.getName());
         }
      } catch (RuntimeException failure) {
         Failures.logUnlessCancelled(LOG, "Cannot open task file in the system application " + file.getName(), failure);
      }
   }

   public void refreshTree() {
      TreeNode root = new DirectoryNode(this.rootFile, true, this.currentProject);
      ((DefaultTreeModel)this.getModel()).setRoot(root);
   }
}
