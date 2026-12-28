package com.homework.plugin.util;

import com.homework.plugin.log.LoggerService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.ui.awt.RelativePoint;
import java.awt.Component;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;
import javax.swing.SwingUtilities;

public final class PopupShow {
   private PopupShow() {
   }

   public static PopupShow.Plan decide(boolean alive, boolean pointReady, boolean hasAnchor) {
      if (!alive) {
         return PopupShow.Plan.SKIP;
      } else if (pointReady) {
         return PopupShow.Plan.AT_POINT;
      } else {
         return hasAnchor ? PopupShow.Plan.UNDERNEATH : PopupShow.Plan.SKIP;
      }
   }

   public static void later(JBPopup popup, Function<JBPopup, RelativePoint> where, Component anchor) {
      SwingUtilities.invokeLater(PluginUnload.guard(() -> {
         RelativePoint computed = null;
         if (alive(popup)) {
            try {
               computed = where.apply(popup);
            } catch (Exception e) {
               Failures.logUnlessCancelled(logger(), "Cannot compute popup position", e);
            }
         }

         RelativePoint point = computed;
         switch (decide(alive(popup), point != null, anchor != null)) {
            case SKIP:
            default:
               break;
            case AT_POINT:
               show(popup, p -> p.show(point));
               break;
            case UNDERNEATH:
               show(popup, p -> p.showUnderneathOf(anchor));
         }
      }));
   }

   public static void later(JBPopup popup, Consumer<JBPopup> how) {
      SwingUtilities.invokeLater(PluginUnload.guard(() -> {
         if (alive(popup)) {
            show(popup, how);
         }
      }));
   }

   private static void show(JBPopup popup, Consumer<JBPopup> how) {
      try {
         how.accept(popup);
      } catch (Exception e) {
         Failures.logUnlessCancelled(logger(), "Cannot show popup", e);
      }
   }

   private static boolean alive(JBPopup popup) {
      return popup != null && !popup.isDisposed();
   }

   private static Logger logger() {
      return ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   }

   public enum Plan {
      SKIP,
      AT_POINT,
      UNDERNEATH;
   }
}
