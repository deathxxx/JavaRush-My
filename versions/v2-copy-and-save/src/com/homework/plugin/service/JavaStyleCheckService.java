package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorStyleFile;
import com.homework.plugin.service.lang.StyleCheckService;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.user.settings.LanguageSettingsVariant;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.util.ResourceUtil;
import com.puppycrawl.tools.checkstyle.Checker;
import com.puppycrawl.tools.checkstyle.ConfigurationLoader;
import com.puppycrawl.tools.checkstyle.PropertiesExpander;
import com.puppycrawl.tools.checkstyle.ConfigurationLoader.IgnoredModulesOptions;
import com.puppycrawl.tools.checkstyle.api.CheckstyleException;
import com.puppycrawl.tools.checkstyle.api.Configuration;
import java.io.File;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.apache.commons.lang3.math.NumberUtils;
import org.xml.sax.InputSource;

public final class JavaStyleCheckService implements StyleCheckService {
   private final TaskFilesService taskFilesService = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
      .getService(TaskFilesService.class);
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   @Override
   public void processStyleCheck(Task task) {
      if (task == null) {
         this.LOG.log(Level.WARNING, "Style check requested with no current task");
         LocalizationService texts = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         PluginNotifications.warn(texts.getString("window.error.title"), texts.getString("task.not.selected"));
      } else {
         MentorStyleFile mentorFile = MentorStyleFile.forCurrentProject(task.getKey(), this.LOG);
         PluginToolWindowManager.getInstance().showStyleCheckTab();
         ApplicationManager.getApplication().runWriteAction(() -> FileDocumentManager.getInstance().saveAllDocuments());
         List<File> javaFilesForTask = (List<File>)ApplicationManager.getApplication()
            .runReadAction(
               () -> this.taskFilesService.getJavaFilesForTask(task).stream().map(virtualFile -> new File(virtualFile.getPath())).collect(Collectors.toList())
            );
         ApplicationManager.getApplication().executeOnPooledThread(() -> {
            mentorFile.started();
            Checker checker = new Checker();

            try {
               this.configureChecker(checker, task, mentorFile);
               checker.process(javaFilesForTask);
            } catch (Exception e) {
               this.LOG.log(Level.SEVERE, "Style check failed with exception : ", e);
            } finally {
               mentorFile.notStarted();
               checker.destroy();
            }
         });
      }
   }

   private void configureChecker(Checker checker, Task task, MentorStyleFile mentorFile) throws CheckstyleException {
      LanguageSettingsVariant interfaceLanguage = ((UserSettingsService)ApplicationManager.getApplication().getService(UserSettingsService.class))
         .getUserSettings()
         .getInterfaceLanguage();
      String localeLanguage;
      String localeCountry;
      String configSuffix;
      switch (interfaceLanguage) {
         case UKRAINIAN:
            localeLanguage = "uk";
            localeCountry = "UA";
            configSuffix = "-ua";
            break;
         case RUSSIAN:
            localeLanguage = "ru";
            localeCountry = "RU";
            configSuffix = "-ru";
            break;
         default:
            localeLanguage = "en";
            localeCountry = "US";
            configSuffix = "";
      }

      checker.setLocaleLanguage(localeLanguage);
      checker.setLocaleCountry(localeCountry);
      checker.setModuleClassLoader(Checker.class.getClassLoader());
      checker.addListener(new StyleCheckService.StyleCheckListener(task, mentorFile));
      String taskId = task.getNormalizedKey();
      String taskLevelString = "" + taskId.charAt(taskId.length() - 4) + taskId.charAt(taskId.length() - 3);
      String configurationForUse = null;
      boolean needShort = false;
      if (!NumberUtils.isDigits(taskLevelString) || Integer.parseInt(taskLevelString) <= 10) {
         needShort = true;
      }

      configurationForUse = needShort ? "style.config.short" + configSuffix + ".xml" : "style.config.general" + configSuffix + ".xml";
      Configuration configuration = ConfigurationLoader.loadConfiguration(
         new InputSource(ResourceUtil.getResourceAsStream(this.getClass().getClassLoader(), "/style-check", configurationForUse)),
         new PropertiesExpander(System.getProperties()),
         IgnoredModulesOptions.EXECUTE
      );
      checker.configure(configuration);
   }
}
