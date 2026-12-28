package com.homework.plugin.service;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.newvfs.BulkFileListener;
import com.intellij.openapi.vfs.newvfs.events.VFileDeleteEvent;
import com.intellij.openapi.vfs.newvfs.events.VFileEvent;
import com.intellij.openapi.vfs.newvfs.events.VFileMoveEvent;
import com.intellij.openapi.vfs.newvfs.events.VFilePropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

public final class TaskGitRootsListener implements BulkFileListener {
   private final Project project;

   public TaskGitRootsListener(Project project) {
      this.project = project;
   }

   public void after(List<? extends VFileEvent> events) {
      if (!this.project.isDisposed()) {
         List<TaskGitRoots.VfsChange> changes = new ArrayList<>();

         for (VFileEvent event : events) {
            if (event instanceof VFileMoveEvent move) {
               add(changes, move.getOldPath(), true);
               add(changes, move.getNewPath(), true);
            } else if (event instanceof VFilePropertyChangeEvent change) {
               if (change.isRename()) {
                  add(changes, change.getOldPath(), true);
                  add(changes, change.getNewPath(), true);
               }
            } else {
               add(changes, event.getPath(), event instanceof VFileDeleteEvent);
            }
         }

         if (!changes.isEmpty()) {
            String src = TaskGitRootsSync.srcOf(this.project);
            TaskGitRoots.VfsReaction reaction = src == null ? null : TaskGitRoots.reactionTo(src, changes);
            if (reaction != null && reaction.any()) {
               TaskGitRootsSync.filesChanged(this.project, reaction.folders(), TaskGitRootsSync.logger());
            }
         }
      }
   }

   private static void add(List<TaskGitRoots.VfsChange> changes, String path, boolean structural) {
      if (TaskGitRoots.mayMatter(path, structural)) {
         changes.add(new TaskGitRoots.VfsChange(path, structural));
      }
   }
}
