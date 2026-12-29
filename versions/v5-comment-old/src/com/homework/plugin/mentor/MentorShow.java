package com.homework.plugin.mentor;

import com.homework.plugin.service.PluginToolWindowManager;
import com.homework.plugin.ui.HtmlSafeText;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.VfsLookup;
import com.homework.plugin.util.WriteIntent;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.FoldRegion;
import com.intellij.openapi.editor.FoldingModel;
import com.intellij.openapi.editor.LogicalPosition;
import com.intellij.openapi.editor.ScrollType;
import com.intellij.openapi.editor.colors.EditorColors;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.markup.HighlighterTargetArea;
import com.intellij.openapi.editor.markup.RangeHighlighter;
import com.intellij.openapi.editor.markup.TextAttributes;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.util.concurrency.EdtExecutorService;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

final class MentorShow {
   private static final Map<RangeHighlighter, MentorShow.Live> LIVE = new ConcurrentHashMap<>();

   private MentorShow() {
   }

   static String open(Project project, String requested, int line) {
      VirtualFile file = file(project, requested);
      Document document = file == null ? null : FileDocumentManager.getInstance().getDocument(file);
      if (document == null) {
         return "NO_SUCH_FILE";
      } else {
         return line > 0 && MentorApi.lines(line, line, document.getLineCount()) == null ? "NO_SUCH_LINE" : WriteIntent.compute(() -> {
            OpenFileDescriptor at = line > 0 ? new OpenFileDescriptor(project, file, line - 1, 0) : new OpenFileDescriptor(project, file);
            return FileEditorManager.getInstance(project).openTextEditor(at, false) == null ? "NO_SUCH_FILE" : "OK";
         });
      }
   }

   static String highlight(Project project, String requested, int from, int to, String note) {
      VirtualFile file = file(project, requested);
      Document document = file == null ? null : FileDocumentManager.getInstance().getDocument(file);
      if (document == null) {
         return "NO_SUCH_FILE";
      }

      int[] lines = MentorApi.lines(from, to, document.getLineCount());
      return lines == null
         ? "NO_SUCH_LINE"
         : WriteIntent.compute(
            () -> {
               Editor editor = FileEditorManager.getInstance(project).openTextEditor(new OpenFileDescriptor(project, file), false);
               if (editor == null) {
                  return "NO_SUCH_FILE";
               }

               removeAll();
               TextAttributes attributes = EditorColorsManager.getInstance().getGlobalScheme().getAttributes(EditorColors.SEARCH_RESULT_ATTRIBUTES);
               RangeHighlighter highlighter = editor.getMarkupModel()
                  .addRangeHighlighter(
                     document.getLineStartOffset(lines[0] - 1), document.getLineEndOffset(lines[1] - 1), 5999, attributes, HighlighterTargetArea.LINES_IN_RANGE
                  );
               String tooltip = MentorApi.note(note);
               if (tooltip != null) {
                  highlighter.setErrorStripeTooltip(HtmlSafeText.escape(tooltip));
               }

               ScheduledFuture<?> removal = EdtExecutorService.getScheduledExecutorInstance().schedule(() -> {
                  if (!PluginUnload.unloading()) {
                     remove(highlighter);
                  }
               }, 30L, TimeUnit.SECONDS);
               LIVE.put(highlighter, new MentorShow.Live(editor, removal));
               int start = highlighter.getStartOffset();
               int end = highlighter.getEndOffset();
               FileEditorManager.getInstance(project).runWhenLoaded(editor, () -> {
                  unfold(editor, start, end);
                  editor.getScrollingModel().scrollTo(new LogicalPosition(lines[0] - 1, 0), ScrollType.CENTER);
               });
               return "OK";
            }
         );
   }

   private static void unfold(Editor editor, int start, int end) {
      if (!editor.isDisposed()) {
         FoldingModel folding = editor.getFoldingModel();
         folding.runBatchFoldingOperation(() -> {
            for (FoldRegion region : folding.getAllFoldRegions()) {
               if (region.isValid() && !region.isExpanded() && MentorApi.hides(region.getStartOffset(), region.getEndOffset(), start, end)) {
                  region.setExpanded(true);
               }
            }
         });
      }
   }

   static String condition() {
      WriteIntent.run(() -> {
         PluginToolWindowManager.getInstance().showConditionToolWindow();
         PluginToolWindowManager.getInstance().showConditionTab();
      });
      return "OK";
   }

   private static VirtualFile file(Project project, String requested) {
      Path path = MentorApi.insideProject(project.getBasePath(), requested);
      if (path == null) {
         return null;
      }

      VirtualFile file = VfsLookup.refreshAndFind(path);
      if (file != null && !file.isDirectory() && !file.getFileType().isBinary()) {
         if (VfsLookup.isStale(file, path)) {
            VfsLookup.refreshNow(file);
         }

         return file;
      } else {
         return null;
      }
   }

   private static void remove(RangeHighlighter highlighter) {
      MentorShow.Live live = LIVE.remove(highlighter);
      if (live != null) {
         live.removal().cancel(false);
         if (!live.editor().isDisposed() && highlighter.isValid()) {
            live.editor().getMarkupModel().removeHighlighter(highlighter);
         }
      }
   }

   static void removeAll() {
      for (RangeHighlighter highlighter : Map.copyOf(LIVE).keySet()) {
         remove(highlighter);
      }
   }

   static {
      PluginUnload.onUnload(MentorShow::removeAll);
   }

   private record Live(Editor editor, ScheduledFuture<?> removal) {
   }
}
