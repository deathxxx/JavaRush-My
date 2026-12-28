package com.homework.plugin.northpanel;

import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.service.PluginPlatform;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.task.Task;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

final class TaskButtonsVisibility implements TaskDispatcher.TaskSelectedListener, TaskDispatcher.TaskFilesOnDiskListener {
   private final ProfessionInfo profession;
   private final PluginPlatform platform;
   private final JComponent run;
   private final JComponent debug;
   private final JComponent styleCheck;
   private final Function<Task, Collection<String>> rootNames;
   private final Executor background;
   private final AtomicLong reads = new AtomicLong();
   private Task shown;
   private long applied;

   TaskButtonsVisibility(ProfessionInfo profession, PluginPlatform platform, JComponent run, JComponent debug, JComponent styleCheck) {
      this(
         profession,
         platform,
         run,
         debug,
         styleCheck,
         TaskButtonsVisibility::readRoot,
         command -> ApplicationManager.getApplication().executeOnPooledThread(command)
      );
   }

   TaskButtonsVisibility(
      ProfessionInfo profession,
      PluginPlatform platform,
      JComponent run,
      JComponent debug,
      JComponent styleCheck,
      Function<Task, Collection<String>> rootNames,
      Executor background
   ) {
      this.profession = profession;
      this.platform = platform;
      this.run = run;
      this.debug = debug;
      this.styleCheck = styleCheck;
      this.rootNames = rootNames;
      this.background = background;
   }

   @Override
   public void taskSelected(Task task) {
      if (SwingUtilities.isEventDispatchThread()) {
         this.show(task);
      } else {
         SwingUtilities.invokeLater(PluginUnload.guard(() -> this.show(task)));
      }
   }

   void show(Task task) {
      this.shown = task;
      TaskButtons.Shown visible = TaskButtons.forTask(this.profession, this.platform, TaskButtons.keyOf(task), false);
      setVisible(this.run, visible.run());
      setVisible(this.debug, visible.debug());
      setVisible(this.styleCheck, visible.styleCheck());
      if (this.asksFolder(task)) {
         this.background.execute(() -> this.runByFolder(task));
      }
   }

   @Override
   public void filesOnDisk(Task task) {
      if (this.asksFolder(task)) {
         this.background.execute(() -> this.runByFolder(task));
      }
   }

   private boolean asksFolder(Task task) {
      return this.run != null && task != null && TaskButtons.asksFolder(TaskButtons.keyOf(task));
   }

   private void runByFolder(Task task) {
      long read = this.reads.incrementAndGet();
      String key = TaskButtons.keyOf(task);
      boolean visible = TaskButtons.forTask(this.profession, this.platform, key, this.rootNames.apply(task)).run();
      SwingUtilities.invokeLater(PluginUnload.guard(() -> {
         if (read > this.applied && this.shown != null && Objects.equals(TaskButtons.keyOf(this.shown), key)) {
            this.applied = read;
            setVisible(this.run, visible);
         }
      }));
   }

   private static Collection<String> readRoot(Task task) {
      try {
         return TaskRootNames.of(TaskRootNames.folderOf(task));
      } catch (RuntimeException failure) {
         return List.of();
      }
   }

   private static void setVisible(JComponent button, boolean visible) {
      if (button != null) {
         button.setVisible(visible);
      }
   }
}
