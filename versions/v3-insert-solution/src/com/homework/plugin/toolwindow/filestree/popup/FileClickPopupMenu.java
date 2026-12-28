package com.homework.plugin.toolwindow.filestree.popup;

import com.homework.plugin.log.PluginLog;
import com.homework.plugin.service.CourseCommandRunner;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.lang.GradleProjects;
import com.homework.plugin.service.lang.SourceCodeFileService;
import com.homework.plugin.task.CourseCommands;
import com.homework.plugin.toolwindow.filestree.FileNode;
import com.intellij.icons.AllIcons.Actions;
import com.intellij.icons.AllIcons.General;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.JBPopupMenu;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.nio.file.Paths;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JMenuItem;

public class FileClickPopupMenu extends JBPopupMenu {
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
   private final FileNode fileNode;

   public FileClickPopupMenu(FileNode fileNode) {
      this.fileNode = fileNode;
      JMenuItem renameFileItem = new JMenuItem();
      renameFileItem.setAction(this.getRenameFileAction());
      renameFileItem.setIcon(Actions.RefactoringBulb);
      JMenuItem deleteFileItem = new JMenuItem();
      deleteFileItem.setAction(this.getDeleteFileAction());
      deleteFileItem.setIcon(Actions.DeleteTag);
      if (fileNode.getVirtualFile().getName().equals("requirements.txt") && fileNode.getVirtualFile().getParent().getName().equals("myproject")) {
         JMenuItem install = new JMenuItem();
         install.setAction(this.getInstallAction(fileNode.getVirtualFile().getCanonicalPath()));
         install.setIcon(Actions.Install);
         this.add(install);
      }

      if (fileNode.getVirtualFile().getName().equals("package.json")) {
         JMenuItem install = new JMenuItem();
         install.setAction(this.getNpmInstallAction(fileNode.getVirtualFile().getCanonicalPath()));
         install.setIcon(Actions.Install);
         this.add(install);
      }

      if (GradleScripts.isGradleScript(fileNode.getVirtualFile().getName())) {
         this.addLinkGradleProjectItem(fileNode.getVirtualFile());
      }

      this.add(renameFileItem);
      this.add(deleteFileItem);
   }

   private Action getDeleteFileAction() {
      final LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      return new AbstractAction(localizer.getString("file.delete")) {
         @Override
         public void actionPerformed(ActionEvent e) {
            String message = localizer.getString("file.delete.question") + " " + FileClickPopupMenu.this.fileNode.getVirtualFile().getName() + " ?";
            String delete = localizer.getString("button.delete");
            String cancel = localizer.getString("button.cancel");
            int answer = Messages.showOkCancelDialog(message, delete, delete, cancel, General.QuestionDialog);
            if (answer == 0) {
               ApplicationManager.getApplication().runWriteAction(() -> {
                  try {
                     FileClickPopupMenu.this.fileNode.getVirtualFile().delete(this);
                     FileClickPopupMenu.this.repaintService.repaintTaskFileTree();
                  } catch (IOException ioException) {
                     PluginLog.severe("Cannot delete file " + FileClickPopupMenu.this.fileNode.getVirtualFile(), ioException);
                  }
               });
            }
         }
      };
   }

   private Action getRenameFileAction() {
      String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("file.rename");
      return new AbstractAction(text) {
         @Override
         public void actionPerformed(ActionEvent e) {
            Thread thread = new Thread(
               () -> ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
                  .getService(SourceCodeFileService.class)
                  .renameFile(FileClickPopupMenu.this.fileNode),
               "RenameFileThread"
            );
            thread.start();
         }
      };
   }

   private Action getInstallAction(final String absoluteFilePath) {
      String text = "Install";
      return new AbstractAction(text) {
         @Override
         public void actionPerformed(ActionEvent e) {
            Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
            CourseCommandRunner.runPipInstall(project, Paths.get(absoluteFilePath).getParent().toString(), absoluteFilePath);
         }
      };
   }

   private Action getNpmInstallAction(final String absoluteFilePath) {
      String text = "Install";
      return new AbstractAction(text) {
         @Override
         public void actionPerformed(ActionEvent e) {
            Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
            CourseCommandRunner.run(project, CourseCommands.npmInstall(Paths.get(absoluteFilePath).getParent().toString()));
         }
      };
   }

   private void addLinkGradleProjectItem(final VirtualFile file) {
      final GradleProjects gradle = GradleProjects.get();
      AnAction platformAction = ActionManager.getInstance().getAction("Gradle.ImportExternalProject");
      final Project project = this.pluginRegistry.getCurrentProject();
      VirtualFile folder = file.getParent();
      boolean known = gradle != null && project != null && folder != null;
      boolean linked = known && gradle.isLinked(project, folder.getPath());
      boolean justLinking = known && GradleScripts.linkingHidesItem(gradle.linkingAgeMillis(project, folder.getPath()));
      if (GradleScripts.showLinkItem(file.getName(), known, platformAction != null, linked, justLinking)) {
         String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("file.gradle.link");
         JMenuItem linkItem = new JMenuItem();
         linkItem.setAction(new AbstractAction(text) {
            @Override
            public void actionPerformed(ActionEvent e) {
               gradle.link(project, file, true);
            }
         });
         linkItem.setIcon(platformAction.getTemplatePresentation().getIcon());
         this.add(linkItem);
      }
   }
}
