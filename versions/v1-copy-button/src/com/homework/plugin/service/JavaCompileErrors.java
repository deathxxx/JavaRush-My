package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorApi;
import com.homework.plugin.mentor.MentorRunWatch;
import com.homework.plugin.mentor.RunRecord;
import com.homework.plugin.task.JavaRunSetup;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.ui.PluginNotifications;
import com.intellij.build.BuildContentManager;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.compiler.CompileContext;
import com.intellij.openapi.compiler.CompilerMessage;
import com.intellij.openapi.compiler.CompilerMessageCategory;
import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.openapi.project.Project;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

public final class JavaCompileErrors {
   public static JavaCompileErrors get() {
      return (JavaCompileErrors)ApplicationManager.getApplication().getService(JavaCompileErrors.class);
   }

   public void explain(Project project, String key, String title, CompileContext context) {
      CompilerMessage[] messages = context == null ? new CompilerMessage[0] : context.getMessages(CompilerMessageCategory.ERROR);
      CompilerMessage first = messages.length > 0 ? messages[0] : null;
      String file = first != null && first.getVirtualFile() != null ? first.getVirtualFile().getName() : null;
      String error = JavaRunSetup.firstError(file, first == null ? null : first.getMessage());
      String shown = title != null ? title : key;
      LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
      PluginNotifications.warnOnce(
         "run.result",
         texts.getString("run.compile.errors.title"),
         String.format(texts.getString("run.compile.errors"), HtmlSafeText.escape(shown), HtmlSafeText.escape(error)),
         texts.getString("build.window.open"),
         () -> openBuildWindow(project)
      );
      ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class))
         .getLogger()
         .log(Level.INFO, "Run: " + key + " did not compile, " + messages.length + " errors");
      MentorRunWatch.buildFailed(project, mentorErrors(project, messages));
   }

   static List<RunRecord.CompileError> mentorErrors(Project project, CompilerMessage[] messages) {
      String base = project == null ? null : project.getBasePath();
      List<RunRecord.CompileError> errors = new ArrayList<>();

      for (CompilerMessage message : messages) {
         String path = message.getVirtualFile() == null ? null : message.getVirtualFile().getPath();
         int line = 0;
         int column = 0;
         if (message.getNavigatable() instanceof OpenFileDescriptor descriptor) {
            line = descriptor.getLine() + 1;
            column = descriptor.getColumn() + 1;
         }

         errors.add(new RunRecord.CompileError(relative(base, path), line, column, message.getMessage()));
      }

      return errors;
   }

   static String relative(String base, String path) {
      return MentorApi.relative(base, path);
   }

   private static void openBuildWindow(Project project) {
      if (project != null && !project.isDisposed()) {
         BuildContentManager.getInstance(project).getOrCreateToolWindow().show();
      }
   }
}
