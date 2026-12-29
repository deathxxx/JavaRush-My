package com.homework.plugin.annotator;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.task.EngineRestrictions;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemDescriptorBase;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.codeInspection.util.IntentionFamilyName;
import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.AnnotationSession;
import com.intellij.lang.annotation.Annotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Key;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementFactory;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiStatement;
import com.intellij.psi.PsiType;
import com.intellij.psi.PsiTypes;
import com.intellij.psi.util.PsiTreeUtil;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

public class EngineSyntaxAnnotator implements Annotator {
   private final String INFO_URL = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
      .getProperty("engine.guide");
   private final Set<String> FORBIDDEN_SYSTEM_METHODS = new HashSet<>(
      Arrays.asList(
         "getProperty",
         "exit",
         "in",
         "setIn",
         "setSecurityManager",
         "getSecurityManager",
         "lineSeparator",
         "clearProperty",
         "console",
         "gc",
         "getEnv",
         "getProperties",
         "identityHashCode",
         "inheritedChannel",
         "load",
         "loadLibrary",
         "mapLibraryName",
         "nanoTime",
         "runFinalization",
         "setProperty",
         "setProperties",
         "getLogger",
         "getenv"
      )
   );
   private static final Key<Boolean> COURSE_PROJECT = Key.create("javarush.engine.restrictions.course.project");

   public void annotate(@NotNull PsiElement psiElement, @NotNull AnnotationHolder annotationHolder) {
      if (psiElement.getContainingFile() instanceof PsiJavaFile javaFile) {
         if (EngineRestrictions.apply(javaFile.getPackageName(), () -> isCourseProject(annotationHolder, psiElement.getProject()))) {
            for (String forbidden_system_method : this.FORBIDDEN_SYSTEM_METHODS) {
               if (psiElement.textMatches(forbidden_system_method)) {
                  this.resolveSystemProblem(psiElement, annotationHolder);
               }
            }

            if (psiElement.textMatches("File") || psiElement.textMatches("Files") || psiElement.textMatches("Path") || psiElement.textMatches("Paths")) {
               this.resolveFilesProblem(psiElement, annotationHolder);
            }
         }
      }
   }

   private void resolveFilesProblem(PsiElement psiElement, AnnotationHolder annotationHolder) {
      ProblemDescriptor problemDescriptor = new ProblemDescriptorBase(
         psiElement, psiElement, "File usage issue", null, ProblemHighlightType.ERROR, false, null, true, true
      );
      LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      String HIGHLIGHT_ERROR_FILE = localizer.getString("annotator.error.file");
      String HIGHLIGHT_ERROR_FILE_LINK = localizer.getString("annotator.error.file.link");
      annotationHolder.newAnnotation(HighlightSeverity.ERROR, HIGHLIGHT_ERROR_FILE)
         .tooltip(String.format(HIGHLIGHT_ERROR_FILE_LINK, this.INFO_URL))
         .newLocalQuickFix(new EngineSyntaxAnnotator.DeleteSystemQuickFix(), problemDescriptor)
         .registerFix()
         .create();
   }

   private void resolveSystemProblem(@NotNull PsiElement psiElement, @NotNull AnnotationHolder annotationHolder) {
      PsiElement firstPreviousSibling = PsiTreeUtil.prevVisibleLeaf(psiElement);
      if (firstPreviousSibling != null && firstPreviousSibling.textMatches(".")) {
         PsiElement secondPreviousSibling = PsiTreeUtil.prevVisibleLeaf(firstPreviousSibling);
         if (secondPreviousSibling != null && secondPreviousSibling.textMatches("System")) {
            ProblemDescriptor problemDescriptor = new ProblemDescriptorBase(
               psiElement, psiElement, "System usage issue", null, ProblemHighlightType.ERROR, false, null, true, true
            );
            LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
            String HIGHLIGHT_ERROR_SYSTEM = localizer.getString("annotator.error.system");
            String HIGHLIGHT_ERROR_SYSTEM_LINK = localizer.getString("annotator.error.system.link");
            if (psiElement.textMatches("exit")) {
               annotationHolder.newAnnotation(HighlightSeverity.ERROR, String.format(HIGHLIGHT_ERROR_SYSTEM, psiElement.getText()))
                  .tooltip(String.format(HIGHLIGHT_ERROR_SYSTEM_LINK, psiElement.getText(), this.INFO_URL))
                  .newLocalQuickFix(new EngineSyntaxAnnotator.DeleteSystemQuickFix(), problemDescriptor)
                  .registerFix()
                  .newLocalQuickFix(new EngineSyntaxAnnotator.ReturnSystemQuickFix(), problemDescriptor)
                  .registerFix()
                  .create();
            } else {
               annotationHolder.newAnnotation(HighlightSeverity.ERROR, String.format(HIGHLIGHT_ERROR_SYSTEM, psiElement.getText()))
                  .tooltip(String.format(HIGHLIGHT_ERROR_SYSTEM_LINK, psiElement.getText(), this.INFO_URL))
                  .newLocalQuickFix(new EngineSyntaxAnnotator.DeleteSystemQuickFix(), problemDescriptor)
                  .registerFix()
                  .create();
            }
         }
      }
   }

   private static boolean isCourseProject(AnnotationHolder holder, Project project) {
      AnnotationSession session = holder.getCurrentAnnotationSession();
      return EngineRestrictions.oncePerPass(
         () -> (Boolean)session.getUserData(COURSE_PROJECT),
         known -> session.putUserData(COURSE_PROJECT, known),
         () -> ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).isCurrentProjectEqualToNeeded(project)
      );
   }

   private static class DeleteSystemQuickFix implements LocalQuickFix {
      @NotNull
      @IntentionFamilyName
      public String getFamilyName() {
         return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("annotator.delete");
      }

      public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor problemDescriptor) {
         PsiElement currentElement = problemDescriptor.getPsiElement();
         PsiStatement parent = (PsiStatement)PsiTreeUtil.getParentOfType(currentElement, PsiStatement.class);
         if (parent != null) {
            parent.delete();
         } else {
            currentElement.delete();
         }
      }
   }

   private static class ReturnSystemQuickFix implements LocalQuickFix {
      @NotNull
      @IntentionFamilyName
      public String getFamilyName() {
         return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("annotator.replace");
      }

      public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor problemDescriptor) {
         PsiElement currentElement = problemDescriptor.getPsiElement();

         for (PsiElement parent = currentElement.getParent();
            !currentElement.getNode().getElementType().toString().equals("METHOD") && parent != null;
            parent = currentElement.getParent()
         ) {
            currentElement = parent;
         }

         if (currentElement instanceof PsiMethod method) {
            PsiElementFactory.getInstance(project);
            PsiType returnType = method.getReturnType();
            String suffix;
            if (PsiTypes.voidType().equals(returnType)) {
               suffix = ";";
            } else if (PsiTypes.booleanType().equals(returnType)) {
               suffix = " false;";
            } else if (PsiTypes.byteType().equals(returnType)
               || PsiTypes.shortType().equals(returnType)
               || PsiTypes.intType().equals(returnType)
               || PsiTypes.longType().equals(returnType)) {
               suffix = " 0;";
            } else if (!PsiTypes.floatType().equals(returnType) && !PsiTypes.doubleType().equals(returnType)) {
               suffix = " null";
            } else {
               suffix = " 0.0;";
            }

            PsiElement fixElement = problemDescriptor.getPsiElement();
            PsiElement aReturn = PsiElementFactory.getInstance(project).createStatementFromText("return" + suffix, null);
            PsiStatement statement = (PsiStatement)PsiTreeUtil.getParentOfType(fixElement, PsiStatement.class);
            if (statement != null) {
               statement.replace(aReturn);
            } else {
               fixElement.replace(aReturn);
            }
         }
      }
   }
}
