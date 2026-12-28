package com.homework.plugin.toolwindow.filestree.popup;

import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.log.PluginLog;
import com.homework.plugin.service.CourseTerminalState;
import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.lang.SourceCodeFileService;
import com.homework.plugin.service.lang.TaskTerminal;
import com.homework.plugin.task.PartKey;
import com.homework.plugin.task.TaskProfileRows;
import com.homework.plugin.toolwindow.filestree.DirectoryNode;
import com.intellij.icons.AllIcons.Actions;
import com.intellij.icons.AllIcons.FileTypes;
import com.intellij.icons.AllIcons.General;
import com.intellij.icons.AllIcons.Nodes;
import com.intellij.ide.util.DirectoryUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.InputValidator;
import com.intellij.openapi.ui.JBPopupMenu;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.NonEmptyInputValidator;
import com.intellij.openapi.util.TextRange;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiDirectory;
import com.intellij.psi.impl.file.PsiDirectoryFactory;
import java.awt.event.ActionEvent;
import java.io.IOException;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JMenuItem;

public class DirectoryClickPopupMenu extends JBPopupMenu {
   private final DirectoryNode directoryNode;
   private final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
   private final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);

   public DirectoryClickPopupMenu(DirectoryNode directoryNode) {
      this.directoryNode = directoryNode;
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      if (settings.getProfessionOrUnknown() == ProfessionInfo.FRONTEND_FULLSTACK || settings.getProfessionOrUnknown() == ProfessionInfo.FRONTEND) {
         JMenuItem createHtmlItem = new JMenuItem();
         createHtmlItem.setAction(this.getHtmlFileAction());
         createHtmlItem.setIcon(FileTypes.Html);
         this.add(createHtmlItem);
         JMenuItem createCssItem = new JMenuItem();
         createCssItem.setAction(this.getCssFileAction());
         createCssItem.setIcon(FileTypes.Css);
         this.add(createCssItem);
         JMenuItem createJSItem = new JMenuItem();
         createJSItem.setAction(this.getJSFileAction());
         createJSItem.setIcon(FileTypes.JavaScript);
         this.add(createJSItem);
      } else if (TaskProfileRows.forKey(PartKey.withoutSuffix(settings.getCurrentTaskKey())).offersSourceFile()) {
         JMenuItem createClassItem = new JMenuItem();
         createClassItem.setAction(this.getCreateClassAction());
         createClassItem.setIcon(
            ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
               .getService(SourceCodeFileService.class)
               .getCreateSourceFileIcon()
         );
         this.add(createClassItem);
      }

      JMenuItem createDirectoryItem = new JMenuItem();
      createDirectoryItem.setAction(this.getCreateDirectoryAction());
      createDirectoryItem.setIcon(Actions.NewFolder);
      JMenuItem createFileItem = new JMenuItem();
      createFileItem.setAction(this.getEmptyFileAction());
      createFileItem.setIcon(FileTypes.Text);
      JMenuItem renameDirectoryItem = new JMenuItem();
      renameDirectoryItem.setAction(this.getRenameDirectoryAction());
      renameDirectoryItem.setIcon(Actions.RefactoringBulb);
      JMenuItem deleteDirectoryItem = new JMenuItem();
      deleteDirectoryItem.setAction(this.getDeleteDirectoryAction());
      deleteDirectoryItem.setIcon(Actions.DeleteTag);
      if (directoryNode.isRootPackage()) {
         renameDirectoryItem.setEnabled(false);
         deleteDirectoryItem.setEnabled(false);
      }

      this.add(createDirectoryItem);
      this.add(createFileItem);
      this.add(renameDirectoryItem);
      this.add(deleteDirectoryItem);
      if (directoryNode.isRootPackage()) {
         this.addOpenTerminalItem();
      }
   }

   private void addOpenTerminalItem() {
      final TaskTerminal terminal = TaskTerminal.get();
      final Project project = this.pluginRegistry.getCurrentProject();
      if (terminal != null && project != null && CourseTerminalState.get().standardApplies()) {
         String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("terminal.open.task.folder");
         JMenuItem openTerminalItem = new JMenuItem();
         openTerminalItem.setAction(new AbstractAction(text) {
            @Override
            public void actionPerformed(ActionEvent e) {
               terminal.openInTaskFolder(project, DirectoryClickPopupMenu.this.directoryNode.getVirtualFile().getPath());
            }
         });
         openTerminalItem.setIcon(Nodes.Console);
         this.addSeparator();
         this.add(openTerminalItem);
      }
   }

   private Action getCreateClassAction() {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      return new AbstractAction(
         ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
            .getService(SourceCodeFileService.class)
            .getCreateSourceFileText()
      ) {
         @Override
         public void actionPerformed(ActionEvent e) {
            ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
               .getService(SourceCodeFileService.class)
               .createSourceFile(DirectoryClickPopupMenu.this.directoryNode);
         }
      };
   }

   private Action getHtmlFileAction() {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      return new AbstractAction(localizer.getString("directory.create.html")) {
         @Override
         public void actionPerformed(ActionEvent e) {
            ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
               .getService(SourceCodeFileService.class)
               .createHtmlFile(DirectoryClickPopupMenu.this.directoryNode);
         }
      };
   }

   private Action getCssFileAction() {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      return new AbstractAction(localizer.getString("directory.create.css")) {
         @Override
         public void actionPerformed(ActionEvent e) {
            ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
               .getService(SourceCodeFileService.class)
               .createCssFile(DirectoryClickPopupMenu.this.directoryNode);
         }
      };
   }

   private Action getJSFileAction() {
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      return new AbstractAction(localizer.getString("directory.create.js")) {
         @Override
         public void actionPerformed(ActionEvent e) {
            ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
               .getService(SourceCodeFileService.class)
               .createJSFile(DirectoryClickPopupMenu.this.directoryNode);
         }
      };
   }

   private Action getEmptyFileAction() {
      final LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      return new AbstractAction(localizer.getString("directory.create.file")) {
         @Override
         public void actionPerformed(ActionEvent e) {
            Project project = DirectoryClickPopupMenu.this.pluginRegistry.getCurrentProject();
            final PsiDirectory psiDirectory = PsiDirectoryFactory.getInstance(project)
               .createDirectory(DirectoryClickPopupMenu.this.directoryNode.getVirtualFile());
            InputValidator inputValidator = new NonEmptyInputValidator() {
               public boolean checkInput(String inputString) {
                  return super.checkInput(inputString);
               }

               public boolean canClose(String inputString) {
                  if (this.checkInput(inputString)) {
                     ApplicationManager.getApplication().runWriteAction(() -> {
                        psiDirectory.createFile(inputString);
                        DirectoryClickPopupMenu.this.repaintService.repaintTaskFileTree();
                     });
                     return true;
                  } else {
                     return false;
                  }
               }
            };
            Messages.showInputDialog(
               project, localizer.getString("directory.create.file.new.name"), localizer.getString("directory.create.file.new"), null, "", inputValidator
            );
         }
      };
   }

   private Action getCreateDirectoryAction() {
      final LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      return new AbstractAction(localizer.getString("directory.create.subdirectory")) {
         @Override
         public void actionPerformed(ActionEvent e) {
            Project project = DirectoryClickPopupMenu.this.pluginRegistry.getCurrentProject();
            final PsiDirectory psiDirectory = PsiDirectoryFactory.getInstance(project)
               .createDirectory(DirectoryClickPopupMenu.this.directoryNode.getVirtualFile());
            String packageName = PsiDirectoryFactory.getInstance(project).getQualifiedName(psiDirectory, true);
            final String initialValue = packageName + ".";
            InputValidator inputValidator = new NonEmptyInputValidator() {
               public boolean checkInput(String inputString) {
                  String packageNamex = inputString.replace(initialValue, "");
                  return super.checkInput(inputString) && inputString.startsWith(initialValue) && StringUtil.isJavaIdentifier(packageNamex);
               }

               public boolean canClose(String inputString) {
                  if (this.checkInput(inputString)) {
                     ApplicationManager.getApplication().runWriteAction(() -> {
                        DirectoryUtil.createSubdirectories(inputString.replace(initialValue, ""), psiDirectory, ".");
                        DirectoryClickPopupMenu.this.repaintService.repaintTaskFileTree();
                     });
                     return true;
                  } else {
                     return false;
                  }
               }
            };
            Messages.showInputDialog(
               project,
               localizer.getString("directory.create.subdirectory.new.name"),
               localizer.getString("directory.create.subdirectory.new"),
               null,
               initialValue,
               inputValidator,
               TextRange.from(initialValue.length(), 0)
            );
         }
      };
   }

   private Action getRenameDirectoryAction() {
      String text = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("directory.rename");
      return new AbstractAction(text) {
         @Override
         public void actionPerformed(ActionEvent e) {
            ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
               .getService(SourceCodeFileService.class)
               .renameDirectory(DirectoryClickPopupMenu.this.directoryNode);
         }
      };
   }

   private Action getDeleteDirectoryAction() {
      final LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      return new AbstractAction(localizer.getString("directory.delete")) {
         @Override
         public void actionPerformed(ActionEvent e) {
            String message = localizer.getString("directory.delete.question")
               + " "
               + DirectoryClickPopupMenu.this.directoryNode.getVirtualFile().getName()
               + " ?";
            String delete = localizer.getString("button.delete");
            String cancel = localizer.getString("button.cancel");
            int answer = Messages.showOkCancelDialog(message, delete, delete, cancel, General.QuestionDialog);
            if (answer == 0) {
               ApplicationManager.getApplication().runWriteAction(() -> {
                  try {
                     DirectoryClickPopupMenu.this.directoryNode.getVirtualFile().delete(this);
                     DirectoryClickPopupMenu.this.repaintService.repaintTaskFileTree();
                  } catch (IOException ioException) {
                     PluginLog.severe("Cannot delete directory " + DirectoryClickPopupMenu.this.directoryNode.getVirtualFile(), ioException);
                  }
               });
            }
         }
      };
   }
}
