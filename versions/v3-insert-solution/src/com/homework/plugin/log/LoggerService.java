package com.homework.plugin.log;

import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class LoggerService {
   private boolean isConfigured = false;
   private Logger logger;

   public Logger getLogger() {
      if (!this.isConfigured) {
         this.configure();
      }

      if (this.logger == null) {
         this.logger = Logger.getLogger("Plugin logger");
      }

      return this.logger;
   }

   public synchronized void configure() {
      if (!this.isConfigured) {
         try {
            this.logger = Logger.getLogger("Plugin logger");
            this.logger.setUseParentHandlers(false);
            Path loggingPath = Path.of(
               System.getProperty("user.home"),
               System.getProperty("file.separator"),
               ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("project.root"),
               System.getProperty("file.separator"),
               "logs"
            );
            Files.createDirectories(loggingPath);
            String logFilePattern = Path.of(loggingPath.toString(), "plugin-logs.log").toString();
            long logFileSize = 52428800L;
            FileHandler fileHandler = new FileHandler(logFilePattern, logFileSize, 1, true);
            fileHandler.setFormatter(new SimpleFormatter() {
               @Override
               public synchronized String format(LogRecord record) {
                  String tag;
                  try {
                     tag = StudentTag.prefix(UserInfo.currentUserId());
                  } catch (Throwable ignored) {
                     tag = StudentTag.prefix(null);
                  }

                  return tag + super.format(record);
               }
            });
            Handler elasticHandler = new ElasticLogsHandler();
            this.logger.addHandler(fileHandler);
            this.logger.addHandler(elasticHandler);
            Logger configured = this.logger;
            PluginUnload.onUnload(() -> {
               for (Handler handler : new Handler[]{elasticHandler, fileHandler}) {
                  configured.removeHandler(handler);
                  handler.close();
               }
            });
         } catch (IOException e) {
            e.printStackTrace();
         }

         this.isConfigured = true;
      }
   }
}
