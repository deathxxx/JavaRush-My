package com.homework.plugin.service;

import com.homework.plugin.service.lang.SourceCodeFileService;
import com.homework.plugin.toolwindow.filestree.DirectoryNode;
import com.homework.plugin.toolwindow.filestree.FileNode;
import com.homework.plugin.util.PluginUnload;
import com.intellij.icons.AllIcons.Nodes;
import com.intellij.ide.actions.newclass.CreateWithTemplatesDialogPanel;
import com.intellij.ide.actions.newclass.CreateWithTemplatesDialogPanel.TemplatePresentation;
import com.intellij.ide.ui.newItemPopup.NewItemPopupUtil;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.JavaDirectoryService;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiDirectory;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.PsiPackage;
import com.intellij.psi.impl.file.PsiDirectoryFactory;
import com.intellij.psi.impl.file.PsiPackageImpl;
import com.intellij.psi.util.PsiUtilCore;
import com.intellij.refactoring.rename.RenameDialog;
import java.util.Arrays;
import java.util.Objects;
import javax.swing.Icon;

public class JavaSourceCodeFileService implements SourceCodeFileService {
   @Override
   public void renameFile(FileNode fileNode) {
      PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      PsiElement[] elementToRename = new PsiElement[1];
      PsiFile psiFile = PsiUtilCore.getPsiFile(pluginRegistry.getCurrentProject(), fileNode.getVirtualFile());
      elementToRename[0] = psiFile;
      if (psiFile instanceof PsiJavaFile javaFile) {
         PsiClass psiClassToRename = Arrays.stream(javaFile.getClasses())
            .filter(psiClass -> Objects.equals(psiClass.getName(), psiFile.getName().replace(".java", "")))
            .findFirst()
            .orElse(null);
         elementToRename[0] = (PsiElement)(psiClassToRename == null ? elementToRename[0] : psiClassToRename);
      }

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
      PsiPackage psiPackage = new PsiPackageImpl(psiDirectory.getManager(), PsiDirectoryFactory.getInstance(project).getQualifiedName(psiDirectory, true));
      RenameDialog renameDialog = new RenameDialog(project, psiPackage, psiDirectory, null) {
         protected void doAction() {
            super.doAction();
            repaintService.repaintTaskFileTree();
         }
      };
      renameDialog.show();
   }

   @Override
   public void createSourceFile(DirectoryNode directoryNode) {
      PluginRegistry pluginRegistry = (PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class);
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      UIRepaintService repaintService = (UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class);
      TemplatePresentation classTemplate = new TemplatePresentation("Class", Nodes.Class, "Class");
      TemplatePresentation interfaceTemplate = new TemplatePresentation("Interface", Nodes.Interface, "Interface");
      TemplatePresentation enumTemplate = new TemplatePresentation("Enum", Nodes.Enum, "Enum");
      CreateWithTemplatesDialogPanel contentPanel = new CreateWithTemplatesDialogPanel("Class", Arrays.asList(classTemplate, interfaceTemplate, enumTemplate));
      JBPopup popup = NewItemPopupUtil.createNewItemPopup(localizer.getString("directory.create.class.new"), contentPanel, contentPanel.getNameField());
      contentPanel.setApplyAction(inputEvent -> {
         String newElementName = contentPanel.getEnteredName();
         if (!StringUtil.isEmptyOrSpaces(newElementName)) {
            PsiDirectory directory = PsiManager.getInstance(pluginRegistry.getCurrentProject()).findDirectory(directoryNode.getVirtualFile());
            if (!Objects.isNull(directory)) {
               PsiClass aClass = JavaDirectoryService.getInstance().createClass(directory, newElementName, contentPanel.getSelectedTemplate());
               repaintService.repaintTaskFileTree();
               FileEditorManager fileEditorManager = FileEditorManager.getInstance(pluginRegistry.getCurrentProject());
               VirtualFile virtualFile = PsiUtilCore.getVirtualFile(aClass);
               if (Objects.nonNull(virtualFile)) {
                  fileEditorManager.openFile(virtualFile, true);
               }

               popup.closeOk(inputEvent);
            }
         }
      });
      popup.showCenteredInCurrentWindow(pluginRegistry.getCurrentProject());
   }

   @Override
   public String getCreateSourceFileText() {
      return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("directory.create.class");
   }

   @Override
   public Icon getCreateSourceFileIcon() {
      return Nodes.Class;
   }
}
