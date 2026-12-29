package com.homework.plugin.user.settings;

public final class SettingsEdit {
   private SettingsEdit() {
   }

   public static UserSettings resolve(UserSettings snapshot, UserSettings edited, UserSettings current) {
      UserSettings result = new UserSettings();
      result.setLightTheme(pick(snapshot.isLightTheme(), edited.isLightTheme(), current.isLightTheme()));
      result.setNoviceMode(pick(snapshot.isNoviceMode(), edited.isNoviceMode(), current.isNoviceMode()));
      result.setCloseFilesOnTaskChange(pick(snapshot.isCloseFilesOnTaskChange(), edited.isCloseFilesOnTaskChange(), current.isCloseFilesOnTaskChange()));
      result.setShowTaskCards(pick(snapshot.isShowTaskCards(), edited.isShowTaskCards(), current.isShowTaskCards()));
      result.setConditionAsPlainText(pick(snapshot.isConditionAsPlainText(), edited.isConditionAsPlainText(), current.isConditionAsPlainText()));
      result.setConditionFont(pick(snapshot.getConditionFont(), edited.getConditionFont(), current.getConditionFont()));
      result.setConditionFontSize(pick(snapshot.getConditionFontSize(), edited.getConditionFontSize(), current.getConditionFontSize()));
      result.setJdkVersion(pick(snapshot.getJdkVersion(), edited.getJdkVersion(), current.getJdkVersion()));
      result.setNorthPanelShown(pick(snapshot.isNorthPanelShown(), edited.isNorthPanelShown(), current.isNorthPanelShown()));
      result.setShowTaskPreview(pick(snapshot.isShowTaskPreview(), edited.isShowTaskPreview(), current.isShowTaskPreview()));
      boolean languageMoved = snapshot.getInterfaceLanguage() != edited.getInterfaceLanguage();
      result.setInterfaceLanguage(languageMoved ? edited.getInterfaceLanguage() : current.getInterfaceLanguage());
      result.setLanguageChosen(current.isLanguageChosen() || languageMoved);
      return result;
   }

   private static <T> T pick(T snapshot, T edited, T current) {
      return edited != snapshot ? edited : current;
   }

   private static boolean pick(boolean snapshot, boolean edited, boolean current) {
      return edited != snapshot ? edited : current;
   }
}
