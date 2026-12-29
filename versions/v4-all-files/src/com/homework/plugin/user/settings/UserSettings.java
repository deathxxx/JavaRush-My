package com.homework.plugin.user.settings;

public class UserSettings {
   private boolean isLightTheme = false;
   private boolean isNoviceMode = true;
   private boolean isCloseFilesOnTaskChange = true;
   private boolean isShowTaskCards = true;
   private boolean isConditionAsPlainText = true;
   private FontSettingsVariant conditionFont = FontSettingsVariant.DIALOG;
   private FontSizeVariant conditionFontSize = FontSizeVariant.DEFAULT;
   private JdkVersionVariant jdkVersion = JdkVersionVariant.JDK13;
   private LanguageSettingsVariant interfaceLanguage = LanguageSettingsVariant.ENGLISH;
   private boolean isLanguageChosen = false;
   private boolean northPanelShown = true;
   private boolean showTaskPreview = true;

   public boolean isLightTheme() {
      return this.isLightTheme;
   }

   public void setLightTheme(boolean lightTheme) {
      this.isLightTheme = lightTheme;
   }

   public boolean isNoviceMode() {
      return this.isNoviceMode;
   }

   public void setNoviceMode(boolean noviceMode) {
      this.isNoviceMode = noviceMode;
   }

   public boolean isCloseFilesOnTaskChange() {
      return this.isCloseFilesOnTaskChange;
   }

   public void setCloseFilesOnTaskChange(boolean closeFilesOnTaskChange) {
      this.isCloseFilesOnTaskChange = closeFilesOnTaskChange;
   }

   public boolean isShowTaskCards() {
      return this.isShowTaskCards;
   }

   public void setShowTaskCards(boolean showTaskCards) {
      this.isShowTaskCards = showTaskCards;
   }

   public boolean isConditionAsPlainText() {
      return this.isConditionAsPlainText;
   }

   public void setConditionAsPlainText(boolean conditionAsPlainText) {
      this.isConditionAsPlainText = conditionAsPlainText;
   }

   public FontSettingsVariant getConditionFont() {
      return this.conditionFont;
   }

   public void setConditionFont(FontSettingsVariant conditionFont) {
      this.conditionFont = conditionFont;
   }

   public FontSizeVariant getConditionFontSize() {
      return this.conditionFontSize;
   }

   public void setConditionFontSize(FontSizeVariant conditionFontSize) {
      this.conditionFontSize = conditionFontSize;
   }

   public JdkVersionVariant getJdkVersion() {
      return this.jdkVersion;
   }

   public void setJdkVersion(JdkVersionVariant jdkVersion) {
      this.jdkVersion = jdkVersion;
   }

   public LanguageSettingsVariant getInterfaceLanguage() {
      return this.interfaceLanguage;
   }

   public void setInterfaceLanguage(LanguageSettingsVariant interfaceLanguage) {
      this.interfaceLanguage = interfaceLanguage;
   }

   public boolean isNorthPanelShown() {
      return this.northPanelShown;
   }

   public void setNorthPanelShown(boolean northPanelShown) {
      this.northPanelShown = northPanelShown;
   }

   public boolean isLanguageChosen() {
      return this.isLanguageChosen;
   }

   public void setLanguageChosen(boolean languageChosen) {
      this.isLanguageChosen = languageChosen;
   }

   public boolean isShowTaskPreview() {
      return this.showTaskPreview;
   }

   public void setShowTaskPreview(boolean showTaskPreview) {
      this.showTaskPreview = showTaskPreview;
   }
}
