package com.homework.plugin.service;

public final class InterfaceScope {
   public static final boolean IDE_CHROME_IS_NOT_OURS = true;
   public static final boolean IDE_THEME_IS_NOT_OURS = true;

   private InterfaceScope() {
   }

   public static boolean restoresIdeChrome(boolean ourCourseProject, boolean alreadyRestored) {
      return !alreadyRestored;
   }

   public static boolean mayHideIdeChrome(boolean ourCourseProject, boolean noviceMode) {
      return false;
   }

   public static boolean mayApplyTheme(boolean ourCourseProject) {
      return false;
   }

   public static boolean proModeShowsIdeChromeAlways() {
      return false;
   }

   public static InterfaceScope.ChromeToRestore chromeToRestore(boolean menuShown, boolean navBarShown) {
      if (menuShown) {
         return InterfaceScope.ChromeToRestore.NOTHING;
      } else {
         return navBarShown ? InterfaceScope.ChromeToRestore.MENU : InterfaceScope.ChromeToRestore.MENU_AND_NAVBAR;
      }
   }

   public enum ChromeToRestore {
      NOTHING,
      MENU,
      MENU_AND_NAVBAR;
   }
}
