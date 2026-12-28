package com.homework.plugin.util;

import com.intellij.ide.plugins.DynamicPluginListener;
import com.intellij.ide.plugins.IdeaPluginDescriptor;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.util.IconLoader;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.jetbrains.annotations.NotNull;

public final class PluginUnloadListener implements DynamicPluginListener {
   static final long[] CLEAR_ICONS_AFTER = new long[]{1L, 3L};

   public void beforePluginUnload(@NotNull IdeaPluginDescriptor pluginDescriptor, boolean isUpdate) {
      if (pluginDescriptor.getPluginClassLoader() == PluginUnloadListener.class.getClassLoader()) {
         Logger log = Logger.getInstance(PluginUnloadListener.class);
         PluginUnload.markUnloading();
         log.info("cleanup before unload: " + PluginUnload.pending() + " step(s)");

         for (Throwable failure : PluginUnload.runAll()) {
            log.warn("cleanup before unload failed", failure);
         }

         IconLoader.clearCache();

         for (long seconds : CLEAR_ICONS_AFTER) {
            CompletableFuture.delayedExecutor(seconds, TimeUnit.SECONDS)
               .execute(() -> ApplicationManager.getApplication().invokeLater(IconLoader::clearCache, ModalityState.any()));
         }
      }
   }
}
