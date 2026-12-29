package com.homework.plugin.ui;

import java.util.List;

public final class CommandTexts {
   public static final String HEADER_RUN = "command.header.run";
   public static final String HEADER_FOLDER = "command.header.folder";
   public static final String EXIT = "command.exit";
   public static final String FAILED = "command.failed";
   public static final String UNSUPPORTED_TITLE = "command.unsupported.title";
   public static final String UNSUPPORTED = "command.unsupported";
   public static final String INTERPRETER_MISSING_TITLE = "command.interpreter.missing.title";
   public static final String INTERPRETER_MISSING = "command.interpreter.missing";
   public static final String RUNNING = "command.running";
   public static final String RESTART = "command.restart";
   public static final String PACKAGES_MISSING = "command.packages.missing";
   public static final String NOTHING_TO_RUN_TITLE = "command.nothing.title";
   public static final String NOTHING_TO_RUN = "command.nothing";
   public static final String PORT_BUSY = "command.port.busy";
   public static final String PORT_OTHER = "command.port.other";
   public static final String PORT_STOP = "command.port.stop";
   public static final String VENDOR_MISSING = "command.vendor.missing";
   public static final String VC_RUNTIME_MISSING = "command.vcruntime.missing";
   public static final String NODE_OLD_TITLE = "command.node.old.title";
   public static final String NODE_OLD = "command.node.old";
   public static final String NODE_OLDER = "command.node.older";
   public static final String NO_RUN_TITLE = "command.norun.title";
   public static final String NO_RUN = "command.norun";
   public static final List<String> ALL = List.of(
      "command.header.run",
      "command.header.folder",
      "command.exit",
      "command.failed",
      "command.unsupported.title",
      "command.unsupported",
      "command.interpreter.missing.title",
      "command.interpreter.missing",
      "command.running",
      "command.restart",
      "command.packages.missing",
      "command.nothing.title",
      "command.nothing",
      "command.port.busy",
      "command.port.other",
      "command.port.stop",
      "command.vendor.missing",
      "command.vcruntime.missing",
      "command.node.old.title",
      "command.node.old",
      "command.node.older",
      "command.norun.title",
      "command.norun"
   );
   public static final List<String> ONE_ARGUMENT = List.of(
      "command.header.run", "command.header.folder", "command.exit", "command.failed", "command.running", "command.port.other"
   );
   public static final List<String> TWO_ARGUMENTS = List.of("command.node.old", "command.node.older");

   private CommandTexts() {
   }
}
