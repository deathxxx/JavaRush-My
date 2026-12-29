package com.homework.plugin.popup.settings;

import com.homework.plugin.service.SqlSettings;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurableProvider;

public final class SqlConfigurableProvider extends ConfigurableProvider {
   public Configurable createConfigurable() {
      return new SqlConfigurable();
   }

   public boolean canCreateConfigurable() {
      return SqlSettings.needed();
   }
}
