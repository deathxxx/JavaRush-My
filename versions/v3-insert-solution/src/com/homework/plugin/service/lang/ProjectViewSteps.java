package com.homework.plugin.service.lang;

import com.homework.plugin.util.Failures;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.logging.Logger;

public final class ProjectViewSteps {
   private ProjectViewSteps() {
   }

   public static <T> ProjectViewSwitch.Plan run(
      boolean hadPrevious,
      List<T> toExclude,
      List<T> toInclude,
      Consumer<Runnable> onEdt,
      Logger log,
      ProjectViewSteps.Step<T> exclude,
      Runnable excludeByFocus,
      ProjectViewSteps.Step<T> include
   ) {
      ProjectViewSwitch.Plan plan = ProjectViewSwitch.decide(hadPrevious, toExclude.size(), toInclude.size());
      if (plan == ProjectViewSwitch.Plan.NOTHING) {
         return plan;
      }

      onEdt.accept(() -> {
         try {
            if (plan == ProjectViewSwitch.Plan.EXCLUDE_AND_INCLUDE) {
               exclude.run(toExclude);
               excludeByFocus.run();
            }

            include.run(toInclude);
         } catch (Exception failure) {
            Failures.logUnlessCancelled(log, "Rider could not rearrange the solution view", failure);
         }
      });
      return plan;
   }

   public static <U, E, V> List<V> toExclude(U url, Function<U, Iterator<E>> entities, Predicate<E> isProjectItem, Function<E, V> view) {
      List<V> list = new ArrayList();
      if (url == null) {
         return list;
      }

      Iterator<E> it = entities.apply(url);

      while (it.hasNext()) {
         E entity = it.next();
         if (isProjectItem.test(entity)) {
            list.add(view.apply(entity));
            break;
         }
      }

      return list;
   }

   @FunctionalInterface
   public interface Step<T> {
      void run(List<T> var1);
   }
}
