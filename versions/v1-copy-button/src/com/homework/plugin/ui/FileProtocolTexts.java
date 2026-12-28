package com.homework.plugin.ui;

import com.homework.plugin.service.lang.V2Layout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

public final class FileProtocolTexts {
   public static final String OUTSIDE_TITLE = "file.protocol.outside.title";
   public static final String OUTSIDE = "file.protocol.outside";
   public static final String SKIPPED_TITLE = "file.protocol.skipped.title";
   public static final String BAD_NAME = "file.protocol.bad.name";
   public static final String BAD_SUM = "file.protocol.bad.sum";
   public static final String LINKS = "file.protocol.links";
   public static final String LINKS_PROGRESS = "file.protocol.links.progress";
   public static final String BAD_RECORD = "file.protocol.bad.record";
   public static final String NOT_WRITTEN = "file.protocol.not.written";
   public static final String BUSY = "file.protocol.busy";
   public static final String BUSY_TAKE = "file.protocol.busy.take";
   public static final String SEND_TITLE = "file.protocol.send.title";
   public static final String SIZE_LIMIT = "file.protocol.size.limit";
   public static final String TOO_BIG = "file.protocol.too.big";
   public static final String OVER_BUDGET = "file.protocol.over.budget";
   public static final String BAD_NAME_SEND = "file.protocol.bad.name.send";
   public static final String CASE_PAIR = "file.protocol.case.pair";
   public static final String AND_MORE = "file.protocol.and.more";
   public static final String SOLUTION_LINK = "file.protocol.solution.link";
   public static final String SOLUTION_BAD = "file.protocol.solution.bad";
   public static final List<String> ONE_ARGUMENT = List.of("file.protocol.solution.link");
   public static final List<String> TWO_ARGUMENTS = List.of(
      "file.protocol.outside",
      "file.protocol.bad.name",
      "file.protocol.bad.sum",
      "file.protocol.links",
      "file.protocol.bad.record",
      "file.protocol.not.written",
      "file.protocol.size.limit",
      "file.protocol.too.big",
      "file.protocol.bad.name.send",
      "file.protocol.case.pair",
      "file.protocol.over.budget",
      "file.protocol.busy"
   );
   public static final List<String> ALL = List.of(
      "file.protocol.outside.title",
      "file.protocol.outside",
      "file.protocol.skipped.title",
      "file.protocol.bad.name",
      "file.protocol.bad.sum",
      "file.protocol.links",
      "file.protocol.links.progress",
      "file.protocol.bad.record",
      "file.protocol.not.written",
      "file.protocol.send.title",
      "file.protocol.size.limit",
      "file.protocol.too.big",
      "file.protocol.bad.name.send",
      "file.protocol.case.pair",
      "file.protocol.and.more",
      "file.protocol.solution.link",
      "file.protocol.solution.bad",
      "file.protocol.over.budget",
      "file.protocol.busy",
      "file.protocol.busy.take"
   );
   static final int NAMES_SHOWN = 5;

   private FileProtocolTexts() {
   }

   public static List<FileProtocolTexts.Notice> notices(String taskKey, V2Layout.Outcome outcome) {
      List<FileProtocolTexts.Notice> notices = new ArrayList<>();

      for (V2Layout.Reason reason : V2Layout.Reason.values()) {
         if (reason != V2Layout.Reason.BUSY) {
            List<String> names = outcome.named(reason).stream().map(name -> RunTexts.shown(name, RunTexts.taskFolder(taskKey))).toList();
            if (!names.isEmpty()) {
               notices.add(
                  new FileProtocolTexts.Notice(
                     taskKey + "#" + occasion(reason),
                     reason == V2Layout.Reason.OUTSIDE ? "file.protocol.outside.title" : "file.protocol.skipped.title",
                     textKey(reason),
                     names
                  )
               );
            }
         }
      }

      return notices;
   }

   public static List<String> staleOccasions(String taskKey, V2Layout.Outcome outcome) {
      List<String> stale = new ArrayList<>();

      for (V2Layout.Reason reason : V2Layout.Reason.values()) {
         if (reason != V2Layout.Reason.BUSY && outcome.named(reason).isEmpty()) {
            stale.add(taskKey + "#" + occasion(reason));
         }
      }

      return stale;
   }

   public static List<FileProtocolTexts.Notice> sendNotices(String taskKey, Map<FileProtocolTexts.SendReason, List<String>> named) {
      List<FileProtocolTexts.Notice> notices = new ArrayList<>();

      for (FileProtocolTexts.SendReason reason : FileProtocolTexts.SendReason.values()) {
         List<String> names = named.getOrDefault(reason, List.of());
         if (!names.isEmpty()) {
            notices.add(new FileProtocolTexts.Notice(taskKey + "#" + reason.occasion, "file.protocol.send.title", reason.textKey, names));
         }
      }

      return notices;
   }

   public static List<String> staleSendOccasions(String taskKey, Map<FileProtocolTexts.SendReason, List<String>> named) {
      List<String> stale = new ArrayList<>();

      for (FileProtocolTexts.SendReason reason : FileProtocolTexts.SendReason.values()) {
         if (named.getOrDefault(reason, List.of()).isEmpty()) {
            stale.add(taskKey + "#" + reason.occasion);
         }
      }

      return stale;
   }

   public static String listed(List<String> names, UnaryOperator<String> escape, String more) {
      StringBuilder listed = new StringBuilder();

      for (int i = 0; i < names.size() && i < 5; i++) {
         if (i > 0) {
            listed.append(", ");
         }

         listed.append(escape.apply(names.get(i)));
      }

      if (names.size() > 5) {
         listed.append(' ').append(String.format(more, names.size() - 5));
      }

      return listed.toString();
   }

   public static String busyOccasion(String folderKey) {
      return folderKey + "#" + occasion(V2Layout.Reason.BUSY);
   }

   public static String busyResourcesOccasion(String folderKey) {
      return folderKey + "#" + occasion(V2Layout.Reason.BUSY) + "-resources";
   }

   public static List<String> busyOccasions(String folderKey) {
      return List.of(busyOccasion(folderKey), busyResourcesOccasion(folderKey));
   }

   static String occasion(V2Layout.Reason reason) {
      return switch (reason) {
         case OUTSIDE -> "outside";
         case BAD_NAME -> "bad-name";
         case BAD_SUM -> "bad-sum";
         case LINK -> "links-not-fetched";
         case BAD_RECORD -> "bad-record";
         case NOT_WRITTEN -> "not-written";
         case BUSY -> "busy";
      };
   }

   static String textKey(V2Layout.Reason reason) {
      return switch (reason) {
         case OUTSIDE -> "file.protocol.outside";
         case BAD_NAME -> "file.protocol.bad.name";
         case BAD_SUM -> "file.protocol.bad.sum";
         case LINK -> "file.protocol.links";
         case BAD_RECORD -> "file.protocol.bad.record";
         case NOT_WRITTEN -> "file.protocol.not.written";
         case BUSY -> "file.protocol.busy";
      };
   }

   public record Notice(String occasion, String titleKey, String textKey, List<String> names) {
   }

   public enum SendReason {
      SIZE_LIMIT("size-limit", "file.protocol.size.limit"),
      TOO_BIG("too-big", "file.protocol.too.big"),
      BAD_NAME("bad-name-send", "file.protocol.bad.name.send"),
      CASE_PAIR("case-pair", "file.protocol.case.pair"),
      OVER_BUDGET("over-budget", "file.protocol.over.budget");

      final String occasion;
      final String textKey;

      SendReason(String occasion, String textKey) {
         this.occasion = occasion;
         this.textKey = textKey;
      }
   }
}
