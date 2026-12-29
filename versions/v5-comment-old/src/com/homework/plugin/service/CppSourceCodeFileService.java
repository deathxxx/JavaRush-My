package com.homework.plugin.service;

import com.homework.plugin.service.lang.SourceCodeFileService;
import com.homework.plugin.toolwindow.filestree.DirectoryNode;
import com.homework.plugin.toolwindow.filestree.FileNode;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.InputValidator;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.NonEmptyInputValidator;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDirectory;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.impl.file.PsiDirectoryFactory;
import com.intellij.psi.util.PsiUtilCore;
import com.intellij.refactoring.rename.RenameDialog;
import com.intellij.ui.IconManager;
import java.util.Objects;
import javax.swing.Icon;

public class CppSourceCodeFileService implements SourceCodeFileService {
   @Override
   public void renameFile(FileNode fileNode) {
      PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      PsiElement[] elementToRename = new PsiElement[1];
      PsiFile psiFile = PsiUtilCore.getPsiFile(pluginRegistry.getCurrentProject(), fileNode.getVirtualFile());
      elementToRename[0] = psiFile;
      ApplicationManager.getApplication().invokeLater(() -> {
         RenameDialog renameDialog = new RenameDialog(pluginRegistry.getCurrentProject(), elementToRename[0], elementToRename[0], null) {
            protected void doAction() {
               super.doAction();
               repaintService.repaintTaskFileTree();
            }
         };
         renameDialog.show();
      }, PluginUnload.EXPIRED);
   }

   @Override
   public void renameDirectory(DirectoryNode directoryNode) {
      PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
      final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      Project project = pluginRegistry.getCurrentProject();
      PsiDirectory psiDirectory = PsiDirectoryFactory.getInstance(project).createDirectory(directoryNode.getVirtualFile());
      RenameDialog renameDialog = new RenameDialog(project, psiDirectory, psiDirectory, null) {
         protected void doAction() {
            super.doAction();
            repaintService.repaintTaskFileTree();
         }
      };
      renameDialog.show();
   }

   @Override
   public void createSourceFile(DirectoryNode directoryNode) {
      final PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
      final UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      Project project = pluginRegistry.getCurrentProject();
      final PsiDirectory psiDirectory = PsiDirectoryFactory.getInstance(project).createDirectory(directoryNode.getVirtualFile());
      InputValidator inputValidator = new NonEmptyInputValidator() {
         public boolean checkInput(String inputString) {
            return super.checkInput(inputString);
         }

         public boolean canClose(String inputString) {
            if (this.checkInput(inputString)) {
               ApplicationManager.getApplication().runWriteAction(() -> {
                  PsiFile file = psiDirectory.createFile(inputString + ".cpp");
                  FileEditorManager fileEditorManager = FileEditorManager.getInstance(pluginRegistry.getCurrentProject());
                  VirtualFile virtualFile = PsiUtilCore.getVirtualFile(file);
                  if (Objects.nonNull(virtualFile)) {
                     fileEditorManager.openFile(virtualFile, true);
                  }

                  repaintService.repaintTaskFileTree();
               });
               return true;
            } else {
               return false;
            }
         }
      };
      Messages.showInputDialog(
         project,
         localizer.getString("directory.create.file.new.name"),
         localizer.getString("directory.create.file.new"),
         IconManager.getInstance().getIcon("icons/expui/fileTypes/cpp.svg", this.getClass().getClassLoader()),
         "",
         inputValidator
      );
   }

   @Override
   public String getCreateSourceFileText() {
      return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("directory.create.file");
   }

   @Override
   public Icon getCreateSourceFileIcon() {
      return IconManager.getInstance().getIcon("icons/expui/fileTypes/cpp.svg", this.getClass().getClassLoader());
   }
}
