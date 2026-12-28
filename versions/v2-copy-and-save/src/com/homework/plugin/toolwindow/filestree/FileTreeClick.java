package com.homework.plugin.toolwindow.filestree;

public final class FileTreeClick {
   private FileTreeClick() {
   }

   public static FileTreeClick.Open open(FileTreeClick.Gesture gesture, int clickCount, boolean systemApp) {
      if (!systemApp) {
         return FileTreeClick.Open.EDITOR;
      }

      return switch (gesture) {
         case SELECTION -> FileTreeClick.Open.NOTHING;
         case CLICK -> clickCount == 2 ? FileTreeClick.Open.SYSTEM_APP : FileTreeClick.Open.NOTHING;
         case ENTER -> FileTreeClick.Open.SYSTEM_APP;
      };
   }

   public static boolean hitsRow(int y, int rowTop, int rowHeight) {
      return rowHeight <= 0 ? false : y >= rowTop && y < rowTop + rowHeight;
   }

   public static FileTreeClick.Action decide(int button, FileTreeClick.Node node) {
      return decide(false, button, node);
   }

   public static FileTreeClick.Action decide(boolean popupTrigger, int button, FileTreeClick.Node node) {
      if (node == null || node == FileTreeClick.Node.NONE) {
         return FileTreeClick.Action.NOTHING;
      } else if (popupTrigger) {
         return node == FileTreeClick.Node.FILE ? FileTreeClick.Action.FILE_MENU : FileTreeClick.Action.DIRECTORY_MENU;
      } else if (button == 1) {
         return node == FileTreeClick.Node.FILE ? FileTreeClick.Action.OPEN_FILE : FileTreeClick.Action.NOTHING;
      } else if (button == 3) {
         return node == FileTreeClick.Node.FILE ? FileTreeClick.Action.FILE_MENU : FileTreeClick.Action.DIRECTORY_MENU;
      } else {
         return FileTreeClick.Action.NOTHING;
      }
   }

   public enum Action {
      OPEN_FILE,
      FILE_MENU,
      DIRECTORY_MENU,
      NOTHING;
   }

   public enum Gesture {
      SELECTION,
      CLICK,
      ENTER;
   }

   public enum Node {
      FILE,
      DIRECTORY,
      NONE;
   }

   public enum Open {
      EDITOR,
      SYSTEM_APP,
      NOTHING;
   }
}
