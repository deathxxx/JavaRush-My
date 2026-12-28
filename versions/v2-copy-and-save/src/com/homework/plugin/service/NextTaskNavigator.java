package com.homework.plugin.service;

import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.client.TaskByKeyAnswer;
import com.homework.plugin.client.dto.PremiumRequired;
import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.task.Course2026Continue;
import com.homework.plugin.task.LevelPageMerge;
import com.homework.plugin.task.NextTask;
import com.homework.plugin.task.Quest;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.ui.PluginNotifications;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.GuardedTask;
import com.homework.plugin.util.Once;
import com.homework.plugin.visualtree.MyTree;
import com.homework.plugin.visualtree.TaskAccessDialogs;
import com.homework.plugin.visualtree.TaskCardClick;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class NextTaskNavigator {
   private static final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   static final int MAX_LEVEL_REQUESTS = 5;
   private static final Map<Long, Consumer<NextTaskNavigator.Found>> ASKS = new ConcurrentHashMap<>();
   private static final AtomicLong TICKETS = new AtomicLong();
   private static final AtomicBoolean openingFirst = new AtomicBoolean();
   private static final Course2026Continue.Unplaceable UNPLACEABLE = new Course2026Continue.Unplaceable();

   private NextTaskNavigator() {
   }

   public static boolean hasNext(Task solved) {
      if (solved == null) {
         return false;
      }

      TaskDispatcher dispatcher = dispatcher();
      return NextTask.worthOffering(NextTask.after(dispatcher.getTaskTree(), solved.getKey(), dispatcher.getStatusIndex()));
   }

   public static void open(Task solved) {
      if (solved != null) {
         step(NextTask.Chain.nextAfter(solved.getKey()), 5, () -> {});
      }
   }

   public static void ask(String key, Consumer<NextTaskNavigator.Found> answer) {
      long ticket = TICKETS.incrementAndGet();
      ASKS.put(ticket, answer);
      NextTask.Chain chain = NextTask.Chain.askAfter(key, ticket);
      step(chain, 5, () -> answered(chain, new NextTaskNavigator.Found(NextTaskNavigator.Kind.FAILED, null)));
   }

   private static boolean answered(NextTask.Chain chain, NextTaskNavigator.Found found) {
      if (chain != null && chain.asks()) {
         Consumer<NextTaskNavigator.Found> answer = ASKS.remove(chain.ask());
         if (answer != null) {
            answer.accept(found);
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean hasFirst() {
      return NextTask.worthOffering(continueChoice(dispatcher()));
   }

   private static NextTask.Choice continueChoice(TaskDispatcher dispatcher) {
      return UNPLACEABLE.continueCourse(dispatcher.getTaskTree(), dispatcher.getStatusIndex(), dispatcher.sessionGeneration());
   }

   public static boolean isOpeningFirst() {
      return openingFirst.get();
   }

   public static void openFirst() {
      if (!openingFirst.compareAndSet(false, true)) {
         LOG.log(Level.INFO, "Continue is already in progress; ignoring the second click");
      } else {
         Runnable release = Once.run(() -> openingFirst.set(false));

         try {
            TaskDispatcher atClick = dispatcher();
            step(NextTask.Chain.continueFrom(NextTask.Current.of(atClick.peekCurrentTask(), atClick.isCurrentTaskShown())), 5, release);
         } catch (Throwable failure) {
            release.run();
            throw failure;
         }
      }
   }

   private static void step(NextTask.Chain chain, int requestsLeft, Runnable onDone) {
      TaskDispatcher dispatcher = dispatcher();
      String currentKey = chain.afterKey();
      NextTask.Choice choice = currentKey == null
         ? continueChoice(dispatcher)
         : NextTask.after(dispatcher.getTaskTree(), currentKey, dispatcher.getStatusIndex());
      switch (choice) {
         case NextTask.Open open:
            if (answered(chain, new NextTaskNavigator.Found(NextTaskNavigator.Kind.OPEN, open.task()))) {
               onDone.run();
               return;
            }

            NextTask.Current now = NextTask.Current.of(dispatcher.peekCurrentTask(), dispatcher.isCurrentTaskShown());
            if (NextTask.leaveToStudent(chain, now)) {
               LOG.log(Level.INFO, "Continue: the student opened " + now.key() + " while the requests were in flight; not opening " + open.task().getKey());
               onDone.run();
               return;
            }

            LOG.log(Level.INFO, "Next task after " + afterWhat(currentKey) + ": opening " + open.task().getKey());
            dispatcher.openTaskDirectly(open.task());
            MyTree tree = ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).getMyTree();
            if (tree != null) {
               tree.revealTask(open.task().getKey());
            }

            onDone.run();
            break;
         case NextTask.Locked locked:
            if (answered(chain, new NextTaskNavigator.Found(NextTaskNavigator.Kind.LOCKED, locked.task()))) {
               onDone.run();
               return;
            }

            LOG.log(
               Level.INFO,
               "Next task after "
                  + afterWhat(currentKey)
                  + " is "
                  + locked.task().getKey()
                  + " with status "
                  + locked.task().getTaskStatus()
                  + "; telling why it is closed"
            );
            TaskAccessDialogs.show(
               TaskCardClick.decide(locked.task().getTaskStatus(), PremiumRequired.isTaskLocked(locked.task().getPremiumRequired()), true), locked.task()
            );
            onDone.run();
            break;
         case NextTask.LoadLevel load:
            if (requestsLeft <= 0) {
               LOG.log(Level.WARNING, "Next task after " + afterWhat(currentKey) + ": 5 levels requested in a row, giving up");
               sayFailed(chain);
               onDone.run();
               return;
            }

            requestLevel(chain, load.quest(), load.level(), requestsLeft - 1, onDone);
            break;
         case NextTask.Nothing nothing:
            TaskTree tree = dispatcher.getTaskTree();
            if (tree != null && (currentKey == null || tree.getTaskByTaskKey(currentKey) != null)) {
               if (answered(chain, new NextTaskNavigator.Found(NextTaskNavigator.Kind.NOTHING, null))) {
                  LOG.log(Level.INFO, "Next task after " + afterWhat(currentKey) + ": nothing left in the course (asked by the AI mentor)");
               } else {
                  LOG.log(
                     Level.INFO,
                     "Next task after "
                        + afterWhat(currentKey)
                        + ": nothing left in the course"
                        + (nothing.couldNotJudge() ? " (some levels could not be judged)" : "")
                  );
                  LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
                  NextTask.Message message = NextTask.messageFor(nothing, currentKey);
                  PluginNotifications.inform(localizer.getString(message.titleKey()), localizer.getString(message.textKey()));
               }
            } else {
               LOG.log(Level.INFO, "Next task after " + afterWhat(currentKey) + ": the solved task is no longer in the tree");
               sayFailed(chain);
            }

            onDone.run();
            break;
         case NextTask.ByKey byKey:
            requestTaskByKey(byKey.key(), chain, requestsLeft, onDone);
            break;
         default:
            throw new MatchException(null, null);
      }
   }

   private static void requestLevel(NextTask.Chain chain, Quest quest, com.homework.plugin.task.Level level, int requestsLeft, Runnable onDone) {
      String currentKey = chain.afterKey();
      String serverKey = quest.questKeyForServer();
      Integer number = level.getIdentifier();
      if (serverKey != null && number != null) {
         LOG.log(Level.INFO, "Next task after " + afterWhat(currentKey) + ": level " + serverKey + "#" + number + " is not loaded, requesting it");
         long bornAt = dispatcher().sessionGeneration();
         ApplicationManager.getApplication()
            .executeOnPooledThread(
               () -> {
                  List<TaskInfo> page;
                  try {
                     page = PluginHttpClient.getInstance().getLevelTasks(serverKey, number);
                  } catch (Throwable failure) {
                     LOG.log(Level.WARNING, "Next task after " + afterWhat(currentKey) + ": cannot load level " + serverKey + "#" + number, failure);
                     GuardedTask.onEdt(() -> {
                        try {
                           sayFailed(chain);
                        } finally {
                           onDone.run();
                        }
                     }, GuardedTask.release(onDone::run));
                     return;
                  }

                  GuardedTask.onEdt(
                     () -> {
                        try {
                           Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
                           TaskDispatcher dispatcher = dispatcher();
                           if (project == null || project.isDisposed() || !dispatcher.treeIsStillWanted(bornAt)) {
                              LOG.log(Level.INFO, "Next task after " + afterWhat(currentKey) + ": the project or session is gone, not opening");
                              onDone.run();
                              return;
                           }

                           if (page == null || !LevelPageMerge.merge(dispatcher.getTaskTree(), serverKey, number, page)) {
                              LOG.log(
                                 Level.WARNING,
                                 "Next task after "
                                    + afterWhat(currentKey)
                                    + ": level "
                                    + serverKey
                                    + "#"
                                    + number
                                    + " did not arrive or is no longer in the tree"
                              );
                              sayFailed(chain);
                              onDone.run();
                              return;
                           }

                           ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).notifyTaskFiltersApplied();
                           step(chain, requestsLeft, onDone);
                        } catch (Throwable var15) {
                           Throwable failure = var15;

                           try {
                              if (failure instanceof Exception problem) {
                                 Failures.logUnlessCancelled(
                                    LOG, "Next task after " + afterWhat(currentKey) + ": cannot apply level " + serverKey + "#" + number, problem
                                 );
                                 sayFailed(chain);
                              }
                           } finally {
                              onDone.run();
                           }

                           if (var15 instanceof Error error) {
                              throw error;
                           }
                        }
                     },
                     GuardedTask.release(onDone::run)
                  );
               }
            );
      } else {
         LOG.log(Level.WARNING, "Next task after " + afterWhat(currentKey) + ": the level to load has no server key or number");
         sayFailed(chain);
         onDone.run();
      }
   }

   private static String afterWhat(String currentKey) {
      return currentKey == null ? "the start of the course" : currentKey;
   }

   private static void sayFailed(NextTask.Chain chain) {
      if (!answered(chain, new NextTaskNavigator.Found(NextTaskNavigator.Kind.FAILED, null))) {
         LocalizationService localizer = (LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class);
         PluginNotifications.warn(localizer.getString("task.next.failed.title"), localizer.getString("task.next.failed"));
      }
   }

   private static TaskDispatcher dispatcher() {
      return (TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class);
   }

   private static void requestTaskByKey(String key, NextTask.Chain chain, int requestsLeft, Runnable onDone) {
      if (requestsLeft <= 0) {
         LOG.log(Level.WARNING, "Continue: 5 requests in a row, giving up on " + key);
         sayFailed(chain);
         onDone.run();
      } else {
         LOG.log(Level.INFO, "Continue (a 2026 course): " + key + " is the task to open and is not in the loaded levels; asking the server where it lies");
         long bornAt = dispatcher().sessionGeneration();
         ApplicationManager.getApplication().executeOnPooledThread(() -> {
            TaskByKeyAnswer answer;
            try {
               answer = PluginHttpClient.getInstance().getTaskByKey(key);
            } catch (Throwable failure) {
               LOG.log(Level.WARNING, "Continue: cannot ask the server for " + key, failure);
               GuardedTask.onEdt(() -> {
                  try {
                     sayFailed(chain);
                  } finally {
                     onDone.run();
                  }
               }, GuardedTask.release(onDone::run));
               return;
            }

            GuardedTask.onEdt(() -> {
               try {
                  Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
                  TaskDispatcher dispatcher = dispatcher();
                  boolean stillWanted = project != null && !project.isDisposed() && dispatcher.treeIsStillWanted(bornAt);
                  switch (Course2026Continue.afterAnswer(answer, key, dispatcher.getTaskTree(), requestsLeft, stillWanted, chain)) {
                     case Course2026Continue.Drop drop:
                        LOG.log(Level.INFO, "Continue: the project or session is gone while asking for " + key + ", not opening");
                        onDone.run();
                        break;
                     case Course2026Continue.LoadLevel load:
                        requestLevel(load.chain(), load.quest(), load.level(), load.requestsLeft(), onDone);
                        break;
                     case Course2026Continue.AskAgain again:
                        step(again.chain(), again.requestsLeft(), onDone);
                        break;
                     case Course2026Continue.GiveUp giveUp:
                        LOG.log(Level.INFO, "Continue: cannot place " + key + " in the tree: " + giveUp.why());
                        if (giveUp.unplaceable()) {
                           UNPLACEABLE.remember(key, dispatcher.sessionGeneration(), dispatcher.getTaskTree());
                        }

                        sayFailed(chain);
                        onDone.run();
                        break;
                     default:
                        throw new MatchException(null, null);
                  }
               } catch (Throwable var20) {
                  Throwable failure = var20;

                  try {
                     if (failure instanceof Exception problem) {
                        Failures.logUnlessCancelled(LOG, "Continue: cannot apply the answer for " + key, problem);
                        sayFailed(chain);
                     }
                  } finally {
                     onDone.run();
                  }

                  if (var20 instanceof Error error) {
                     throw error;
                  }
               }
            }, GuardedTask.release(onDone::run));
         });
      }
   }

   public record Found(NextTaskNavigator.Kind kind, Task task) {
   }

   public enum Kind {
      OPEN,
      LOCKED,
      NOTHING,
      FAILED;
   }
}
