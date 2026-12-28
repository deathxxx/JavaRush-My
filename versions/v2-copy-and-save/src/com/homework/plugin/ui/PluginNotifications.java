package com.homework.plugin.ui;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.PluginRegistry;
import com.intellij.notification.Notification;
import com.intellij.notification.NotificationAction;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationListener;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class PluginNotifications {
   public static final String GROUP_ID = "com.homework.plugin.notifications";
   private static final Map<String, Notification> LAST_BY_KEY = new HashMap<>();
   static PluginNotifications.Screen screen = new PluginNotifications.IdeScreen();
   public static final String PROGRAMS_GROUP = "com.homework.plugin.notifications.programs";

   private PluginNotifications() {
   }

   public static void inform(String title, String text) {
      show(title, text, null, null, NotificationType.INFORMATION);
   }

   public static void warn(String title, String text) {
      show(title, text, null, null, NotificationType.WARNING);
   }

   public static void warnOnce(String key, String title, String text) {
      synchronized (LAST_BY_KEY) {
         Notification previous = LAST_BY_KEY.remove(key);
         if (previous != null) {
            previous.expire();
         }
      }

      Notification shown = show(title, text, null, null, NotificationType.WARNING);
      if (shown != null) {
         synchronized (LAST_BY_KEY) {
            LAST_BY_KEY.put(key, shown);
         }
      }
   }

   public static void offerOnce(String key, String title, String text, String actionText, Runnable action) {
      synchronized (LAST_BY_KEY) {
         Notification previous = LAST_BY_KEY.remove(key);
         if (previous != null) {
            previous.expire();
         }
      }

      Notification shown = show(title, text, actionText, action, NotificationType.INFORMATION);
      if (shown != null) {
         synchronized (LAST_BY_KEY) {
            LAST_BY_KEY.put(key, shown);
         }

         shown.whenExpired(() -> {
            synchronized (LAST_BY_KEY) {
               LAST_BY_KEY.remove(key, shown);
            }
         });
      }
   }

   public static void expire(String key) {
      synchronized (LAST_BY_KEY) {
         Notification previous = LAST_BY_KEY.remove(key);
         if (previous != null) {
            screen.expire(previous);
         }
      }
   }

   public static void offer(String title, String text, String actionText, Runnable action) {
      show(title, text, actionText, action, NotificationType.INFORMATION);
   }

   private static Notification show(String title, String text, String actionText, Runnable action, NotificationType type) {
      try {
         String body = htmlBody(text);
         Notification notification = NotificationGroupManager.getInstance()
            .getNotificationGroup("com.homework.plugin.notifications")
            .createNotification(title, body, type);
         if (actionText != null && action != null) {
            notification.addAction(button(actionText, action));
         }

         if (body.contains("<a ")) {
            notification.setListener(NotificationListener.URL_OPENING_LISTENER);
         }

         notification.notify(currentProject());
         return notification;
      } catch (Exception e) {
         logger().log(Level.WARNING, "Cannot show notification", e);
         return null;
      }
   }

   static NotificationAction button(String actionText, Runnable action) {
      NotificationAction button = NotificationAction.createSimpleExpiring(actionText, action);
      button.getTemplatePresentation().setApplicationScope(true);
      return button;
   }

   private static Project currentProject() {
      Project current = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
      if (current != null && !current.isDisposed()) {
         return current;
      }

      Project[] open = ProjectManager.getInstance().getOpenProjects();
      return open.length > 0 ? open[0] : null;
   }

   private static Logger logger() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }

   public static void warnOnce(String key, String title, String text, String actionText, Runnable action) {
      synchronized (LAST_BY_KEY) {
         Notification previous = LAST_BY_KEY.remove(key);
         if (previous != null) {
            previous.expire();
         }
      }

      Notification shown = show(title, text, actionText, action, NotificationType.WARNING);
      if (shown != null) {
         synchronized (LAST_BY_KEY) {
            LAST_BY_KEY.put(key, shown);
         }

         shown.whenExpired(() -> {
            synchronized (LAST_BY_KEY) {
               LAST_BY_KEY.remove(key, shown);
            }
         });
      }
   }

   public static boolean warnOnce(String key, String title, String text, List<PluginNotifications.Button> buttons) {
      return showOnce("com.homework.plugin.notifications", key, title, text, buttons, NotificationType.WARNING, null, null);
   }

   public static boolean informOnce(String key, String title, String text) {
      return showOnce("com.homework.plugin.notifications", key, title, text, List.of(), NotificationType.INFORMATION, null, null);
   }

   private static boolean showOnce(
      String group,
      String key,
      String title,
      String text,
      List<PluginNotifications.Button> buttons,
      NotificationType type,
      Project project,
      Runnable goneWithProject
   ) {
      PluginNotifications.Screen on = screen;
      synchronized (LAST_BY_KEY) {
         Notification previous = LAST_BY_KEY.remove(key);
         if (previous != null) {
            on.expire(previous);
         }
      }

      Notification shown = on.show(group, title, text, buttons, type, project);
      if (shown == null) {
         return false;
      }

      synchronized (LAST_BY_KEY) {
         LAST_BY_KEY.put(key, shown);
      }

      on.whenExpired(shown, () -> {
         synchronized (LAST_BY_KEY) {
            LAST_BY_KEY.remove(key, shown);
         }

         if (goneWithProject != null && on.closed(project)) {
            goneWithProject.run();
         }
      });
      return true;
   }

   private static Notification show(String group, String title, String text, List<PluginNotifications.Button> buttons, NotificationType type, Project project) {
      try {
         String body = htmlBody(text);
         Notification notification = NotificationGroupManager.getInstance().getNotificationGroup(group).createNotification(title, body, type);

         for (PluginNotifications.Button each : buttons) {
            notification.addAction(button(each.text(), each.action(), each.expires()));
         }

         if (body.contains("<a ")) {
            notification.setListener(NotificationListener.URL_OPENING_LISTENER);
         }

         notification.notify(project != null ? project : currentProject());
         return notification;
      } catch (Exception e) {
         logger().log(Level.WARNING, "Cannot show notification", e);
         return null;
      }
   }

   static NotificationAction button(String actionText, Runnable action, boolean expires) {
      if (expires) {
         return button(actionText, action);
      }

      NotificationAction button = NotificationAction.createSimple(actionText, action);
      button.getTemplatePresentation().setApplicationScope(true);
      return button;
   }

   private static String htmlBody(String text) {
      return text == null ? "" : (text.contains("<br>") ? text : text.replace("\n", "<br>"));
   }

   public static boolean warnOnceIn(Project project, String key, String title, String text, List<PluginNotifications.Button> buttons, Runnable goneWithProject) {
      return !screen.alive(project)
         ? false
         : showOnce("com.homework.plugin.notifications", key, title, text, buttons, NotificationType.WARNING, project, goneWithProject);
   }

   public static boolean warnOnceIn(
      String group, Project project, String key, String title, String text, List<PluginNotifications.Button> buttons, Runnable goneWithProject
   ) {
      return !screen.alive(project) ? false : showOnce(group, key, title, text, buttons, NotificationType.WARNING, project, goneWithProject);
   }

   public static boolean informOnceIn(String group, Project project, String key, String title, String text) {
      return !screen.alive(project) ? false : showOnce(group, key, title, text, List.of(), NotificationType.INFORMATION, project, null);
   }

   public record Button(String text, Runnable action, boolean expires) {
   }

   private static final class IdeScreen implements PluginNotifications.Screen {
      @Override
      public Notification show(String group, String title, String text, List<PluginNotifications.Button> buttons, NotificationType type, Project project) {
         return PluginNotifications.show(group, title, text, buttons, type, project);
      }

      @Override
      public void expire(Notification notification) {
         notification.expire();
      }

      @Override
      public void whenExpired(Notification notification, Runnable action) {
         notification.whenExpired(action);
      }

      @Override
      public boolean alive(Project project) {
         return project != null && !project.isDisposed();
      }

      @Override
      public boolean closed(Project project) {
         return project != null && (project.isDisposed() || !project.isOpen());
      }
   }

   interface Screen {
      Notification show(String var1, String var2, String var3, List<PluginNotifications.Button> var4, NotificationType var5, Project var6);

      void expire(Notification var1);

      void whenExpired(Notification var1, Runnable var2);

      boolean alive(Project var1);

      boolean closed(Project var1);
   }
}
