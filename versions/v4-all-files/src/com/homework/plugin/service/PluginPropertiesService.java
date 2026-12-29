package com.homework.plugin.service;

import com.intellij.util.ResourceUtil;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class PluginPropertiesService {
   private final Properties properties = new Properties();

   public PluginPropertiesService() {
      try (InputStream generalProperties = ResourceUtil.getResourceAsStream(this.getClass().getClassLoader(), "/config", "plugin.properties")) {
         this.properties.load(generalProperties);
      } catch (IOException ex) {
         throw new RuntimeException(ex);
      }

      try (InputStream productProperties = ResourceUtil.getResourceAsStream(this.getClass().getClassLoader(), "/config", "product.properties")) {
         this.properties.load(productProperties);
      } catch (IOException ex) {
         throw new RuntimeException(ex);
      }
   }

   public String getProperty(String key) {
      return this.properties.getProperty(key);
   }

   public String getPropertyOrDefault(String key, String defaultValue) {
      return this.properties.getProperty(key, defaultValue);
   }
}
