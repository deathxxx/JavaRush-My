package com.homework.plugin.log;

import java.util.logging.Level;
import java.util.logging.LogRecord;

public class LogMessage {
   public Level level;
   public String sourceClassName;
   public String sourceMethodName;
   public String message;
   public String loggerName;
   public Throwable thrown;

   public LogMessage() {
   }

   public LogMessage(LogRecord logRecord) {
      this.level = logRecord.getLevel();
      this.sourceClassName = logRecord.getSourceClassName();
      this.sourceMethodName = logRecord.getSourceMethodName();
      this.message = logRecord.getMessage();
      this.loggerName = logRecord.getLoggerName();
      this.thrown = logRecord.getThrown();
   }
}
