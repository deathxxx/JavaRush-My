package com.homework.plugin.mentor;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.TaskByKeyAnswer;
import com.homework.plugin.client.dto.PremiumRequired;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.RunClick;
import com.homework.plugin.service.NextTaskNavigator;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.TaskValidationService;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.lang.StyleCheckService;
import com.homework.plugin.service.lang.TaskRunDebugService;
import com.homework.plugin.task.SharedTaskLookup;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.WriteIntent;
import com.homework.plugin.visualtree.MyTree;
import com.homework.plugin.visualtree.TaskCardClick;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;

final class MentorLevers {
   static final String VALIDATE_DAY = "javarush.plugin.mentor.validate.day";
   static final String VALIDATE_COUNT = "javarush.plugin.mentor.validate.count";
   static final String STUDENT_VALIDATE_DAY = "javarush.plugin.mentor.validate.student.day";
   static final String STUDENT_VALIDATE_COUNT = "javarush.plugin.mentor.validate.student.count";

   private MentorLevers() {
   }

   static String validate(String key, String by) {
      boolean student = "student".equals(by);
      Task task = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).peekCurrentTask();
      if (task != null && MentorApi.sameTask(key, task.getKey())) {
         TaskValidationService validation = (TaskValidationService)ApplicationManager.getApplication().getService(TaskValidationService.class);
         if (validation.isValidating()) {
            return MentorApi.refusal("BUSY");
         }

         PropertiesComponent settings = PropertiesComponent.getInstance();
         LocalDate today = LocalDate.now();
         String dayKey = student ? "javarush.plugin.mentor.validate.student.day" : "javarush.plugin.mentor.validate.day";
         String countKey = student ? "javarush.plugin.mentor.validate.student.count" : "javarush.plugin.mentor.validate.count";
         int count = MentorApi.countToday(settings.getValue(dayKey), settings.getInt(countKey, 0), today);
         int apiToday = MentorApi.countToday(
               settings.getValue("javarush.plugin.mentor.validate.day"), settings.getInt("javarush.plugin.mentor.validate.count", 0), today
            )
            + MentorApi.countToday(
               settings.getValue("javarush.plugin.mentor.validate.student.day"), settings.getInt("javarush.plugin.mentor.validate.student.count", 0), today
            );
         ZonedDateTime now = ZonedDateTime.now();
         MentorApi.Limit limit = !MentorApi.limitsOn(System.getProperty("javarush.plugin.mentor.validate-limit"))
            ? null
            : MentorApi.withApiDaily(
               student
                  ? MentorApi.studentValidateLimit(now, validation.lastEndedMillis(), count)
                  : MentorApi.validateLimit(now, validation.lastEndedMillis(), count),
               now,
               apiToday
            );
         if (limit != null) {
            return MentorApi.limit(limit);
         }

         log(
            "Validation of "
               + task.getKey()
               + " is requested "
               + (student ? "by the student in the terminal" : "by the AI mentor")
               + " ("
               + (count + 1)
               + " today)"
         );
         String startedBy = student ? "api-student" : "api";
         if (!WriteIntent.compute(() -> validation.validateForMentor(task, startedBy))) {
            return MentorApi.refusal("BUSY");
         }

         settings.setValue(dayKey, today.toString());
         settings.setValue(countKey, count + 1, 0);
         return MentorApi.refusal("STARTED");
      } else {
         return MentorApi.refusal("NO_TASK");
      }
   }

   static String run(String key, MentorApi.TaskView view) {
      Task task = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).peekCurrentTask();
      String refusal = MentorApi.leverRefusal(key, task == null ? null : task.getKey(), view, "run");
      if (refusal != null) {
         return MentorApi.refusal(refusal);
      }

      log("Run of " + task.getKey() + " is requested by the AI mentor");
      TaskRunDebugService module = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(TaskRunDebugService.class);
      WriteIntent.run(() -> RunClick.run(task, module, "api"));
      return MentorApi.refusal("STARTED");
   }

   static String input(String key, String text) {
      if (text == null) {
         return MentorApi.refusal("ERROR");
      }

      Task task = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).peekCurrentTask();
      if (task != null && MentorApi.sameTask(key, task.getKey())) {
         MentorLiveRun run = MentorRunWatch.live(task.getKey());
         if (run == null) {
            return MentorApi.refusal("NO_RUN");
         }

         String code = WriteIntent.compute(() -> run.send(text));
         log("Input to the running program of " + task.getKey() + " from the AI mentor: " + code);
         return MentorApi.refusal(code);
      } else {
         return MentorApi.refusal("NO_TASK");
      }
   }

   static String style(String key, MentorApi.TaskView view) {
      Task task = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).peekCurrentTask();
      String refusal = MentorApi.leverRefusal(key, task == null ? null : task.getKey(), view, "style");
      if (refusal != null) {
         return MentorApi.refusal(refusal);
      }

      log("Style check of " + task.getKey() + " is requested by the AI mentor");
      StyleCheckService service = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(StyleCheckService.class);
      WriteIntent.run(() -> service.processStyleCheck(task));
      return MentorApi.refusal("STARTED");
   }

   static String openTask(String key, Consumer<String> later) {
      TaskDispatcher dispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
      TaskValidationService validation = (TaskValidationService)ApplicationManager.getApplication().getService(TaskValidationService.class);
      Task current = dispatcher.peekCurrentTask();
      TaskTree tree = dispatcher.getTaskTree();
      Task inTree = tree != null && key != null ? tree.getTaskByTaskKey(key) : null;
      MentorApi.OpenTask decision = MentorApi.openTask(
         key, validation.isValidating(), current == null ? null : current.getKey(), inTree != null, inTree != null && opensOnClick(inTree)
      );
      switch (decision) {
         case BUSY:
            return MentorApi.refusal("BUSY");
         case NOT_IN_COURSE:
            return MentorApi.refusal("NOT_IN_COURSE");
         case UNAVAILABLE:
            return MentorApi.refusal("UNAVAILABLE");
         case CURRENT:
            return MentorApi.refusal("STARTED");
         case OPEN:
            log("Task " + key + " is opened by the student from the terminal");
            WriteIntent.run(() -> dispatcher.openTaskDirectly(inTree));
            reveal(key);
            return MentorApi.refusal("STARTED");
         default:
            askServer(dispatcher, key, later);
            return null;
      }
   }

   static String nextTask(String key, Consumer<String> later) {
      TaskDispatcher dispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
      TaskTree tree = dispatcher.getTaskTree();
      String refusal = MentorApi.nextTaskRefusal(key, tree != null && key != null && tree.getTaskByTaskKey(key) != null);
      if (refusal != null) {
         return MentorApi.refusal(refusal);
      }

      NextTaskNavigator.ask(
         key,
         found -> later.accept(
            MentorApi.nextTask(next(found.kind()), found.task() == null ? null : found.task().getKey(), found.task() == null ? null : found.task().getTitle())
         )
      );
      return null;
   }

   static MentorApi.Next next(NextTaskNavigator.Kind kind) {
      return switch (kind) {
         case OPEN -> MentorApi.Next.OPEN;
         case LOCKED -> MentorApi.Next.LOCKED;
         case NOTHING -> MentorApi.Next.NOTHING;
         case FAILED -> MentorApi.Next.FAILED;
      };
   }

   static String openNext(String key) {
      TaskDispatcher dispatcher = (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
      TaskValidationService validation = (TaskValidationService)ApplicationManager.getApplication().getService(TaskValidationService.class);
      Task current = dispatcher.peekCurrentTask();
      TaskTree tree = dispatcher.getTaskTree();
      String refusal = MentorApi.openNextRefusal(
         key, validation.isValidating(), current == null ? null : current.getKey(), tree != null && key != null && tree.getTaskByTaskKey(key) != null
      );
      if (refusal != null) {
         return MentorApi.refusal(refusal);
      }

      log("Next task after " + key + " is requested by the student from the terminal");
      WriteIntent.run(() -> {
         dispatcher.closeSolvedPopup();
         NextTaskNavigator.open(current);
      });
      return MentorApi.refusal("STARTED");
   }

   static boolean opensOnClick(Task task) {
      return TaskCardClick.decide(task.getTaskStatus(), PremiumRequired.isTaskLocked(task.getPremiumRequired()), true, false, task.getKey())
         == TaskCardClick.Action.OPEN_DIRECTLY;
   }

   private static void askServer(TaskDispatcher dispatcher, String key, Consumer<String> later) {
      long bornAt = dispatcher.sessionGeneration();
      ApplicationManager.getApplication().executeOnPooledThread(() -> {
         TaskByKeyAnswer answer;
         try {
            answer = PluginHttpClient.getInstance().getTaskByKey(key);
         } catch (RuntimeException | LinkageError failed) {
            log("Task " + key + " for the terminal: no answer to the request by key: " + failed);
            later.accept(MentorApi.refusal("ERROR"));
            return;
         }

         ApplicationManager.getApplication().invokeLater(() -> {
            String code = "ERROR";

            try {
               if (dispatcher.treeIsStillWanted(bornAt)) {
                  boolean answered = answer != null && answer.kind() != TaskByKeyAnswer.Kind.NO_ANSWER;
                  boolean found = SharedTaskLookup.judgeByKey(answer, key, dispatcher.getTaskTree()) == SharedTaskLookup.ByKey.OPEN;
                  Task task = found ? SharedTaskLookup.pick(List.of(answer.task()), key) : null;
                  code = MentorApi.openTaskByKey(answered, task != null, task != null && opensOnClick(task));
                  if ("STARTED".equals(code)) {
                     log("Task " + key + " is opened by the student from the terminal via a request by key");
                     dispatcher.openTaskFromServer(task, answer.task());
                  }

                  return;
               }

               code = "NOT_IN_COURSE";
            } finally {
               later.accept(MentorApi.refusal(code));
            }
         }, ModalityState.nonModal(), PluginUnload.EXPIRED);
      });
   }

   private static void reveal(String key) {
      try {
         MyTree tree = ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).getMyTree();
         if (tree != null) {
            tree.revealTask(key);
         }
      } catch (RuntimeException | LinkageError notShown) {
         log("Task " + key + " is not revealed in the tree: " + notShown);
      }
   }

   private static void log(String message) {
      try {
         ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger().log(Level.INFO, message);
      } catch (RuntimeException | LinkageError var2) {
      }
   }
}
