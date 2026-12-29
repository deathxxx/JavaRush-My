package com.homework.plugin.service.lang;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.toolwindow.filestree.DirectoryNode;
import com.homework.plugin.toolwindow.filestree.FileNode;
import com.intellij.icons.AllIcons.FileTypes;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.InputValidator;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.NonEmptyInputValidator;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDirectory;
import com.intellij.psi.PsiFile;
import com.intellij.psi.impl.file.PsiDirectoryFactory;
import com.intellij.psi.util.PsiUtilCore;
import java.util.Objects;
import javax.swing.Icon;

public interface SourceCodeFileService {
   void renameFile(FileNode var1);

   void renameDirectory(DirectoryNode var1);

   void createSourceFile(DirectoryNode var1);

   String getCreateSourceFileText();

   Icon getCreateSourceFileIcon();

   default void createHtmlFile(DirectoryNode directoryNode) {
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
                  PsiFile file = psiDirectory.createFile(inputString + ".html");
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
         project, localizer.getString("directory.create.html.new.name"), localizer.getString("directory.create.html.new"), FileTypes.Html, "", inputValidator
      );
   }

   default void createCssFile(DirectoryNode directoryNode) {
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
                  PsiFile file = psiDirectory.createFile(inputString + ".css");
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
         project, localizer.getString("directory.create.css.new.name"), localizer.getString("directory.create.css.new"), FileTypes.Css, "", inputValidator
      );
   }

   default void createJSFile(DirectoryNode directoryNode) {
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
                  PsiFile file = psiDirectory.createFile(inputString + ".js");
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
         project, localizer.getString("directory.create.js.new.name"), localizer.getString("directory.create.js.new"), FileTypes.JavaScript, "", inputValidator
      );
   }
}
