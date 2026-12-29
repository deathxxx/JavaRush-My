package com.homework.plugin.service;

import com.homework.plugin.client.dto.user.ProfessionName;
import com.homework.plugin.task.GameEngine;
import com.homework.plugin.util.BusyFlag;
import com.homework.plugin.util.Failures;
import com.homework.plugin.util.PluginUnload;
import com.homework.plugin.util.VfsLookup;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task.Backgroundable;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.projectRoots.SdkModificator;
import com.intellij.openapi.roots.OrderRootType;
import com.intellij.openapi.roots.ProjectRootManager;
import com.intellij.openapi.vfs.JarFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

final class GameEngineSdk {
   private static final BusyFlag downloading = new BusyFlag();
   private final GameEngineSdk.Fetch fetch;
   private final String url;
   private final GameEngineSdk.Effects effects;
   private final Predicate<Path> usable;
   private final Logger log;

   GameEngineSdk(GameEngineSdk.Fetch fetch, String url, GameEngineSdk.Effects effects, Predicate<Path> usable, Logger log) {
      this.fetch = fetch;
      this.url = url;
      this.effects = effects;
      this.usable = usable;
      this.log = log;
   }

   static GameEngine.Action check(Project project, String sdkName, GameEngineSdk.Fetch fetch, String url, Supplier<Path> jar, Logger log) {
      if (project != null && !project.isDisposed()) {
         Sdk sdk = brandSdk(project, sdkName);
         if (sdk == null) {
            return GameEngine.Action.NONE;
         }

         PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
         boolean studentKnown = ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).isStudentKnown();
         return new GameEngineSdk(fetch, url, new GameEngineSdk.Platform(project, sdkName, log), GameEngine::isUsableJar, log)
            .ensure(studentKnown, ProfessionName.asSent(settings.getMeProfile()), sdk.getRootProvider().getUrls(OrderRootType.CLASSES), jar);
      } else {
         return GameEngine.Action.NONE;
      }
   }

   GameEngine.Action ensure(boolean studentKnown, String professionName, String[] classUrls, Supplier<Path> jar) {
      if (studentKnown && GameEngine.isNeeded(professionName)) {
         Path path = jar.get();
         GameEngine.Action action = GameEngine.action(Arrays.asList(classUrls), GameEngine.rootUrl(path.toString()), this.usable.test(path));
         if (action == GameEngine.Action.ADD_ROOT) {
            this.log.log(Level.INFO, "Game engine is on disk but not in the SDK; adding the root");
            this.effects.putRoot(path);
         } else if (action == GameEngine.Action.DOWNLOAD) {
            this.download(path);
         }

         return action;
      } else {
         return GameEngine.Action.NONE;
      }
   }

   private void download(Path jar) {
      long ticket = downloading.tryAcquire();
      if (ticket != 0L) {
         boolean handedOver = false;

         try {
            this.effects.inBackground(indicator -> {
               try {
                  return this.save(jar, indicator);
               } finally {
                  downloading.release(ticket);
               }
            }, () -> this.effects.putRoot(jar), () -> downloading.release(ticket));
            handedOver = true;
         } finally {
            if (!handedOver) {
               downloading.release(ticket);
            }
         }
      }
   }

   boolean save(Path jar, ProgressIndicator indicator) {
      Path downloaded = this.fetch.fetch(this.url, jar.getParent(), indicator);
      if (downloaded == null) {
         return false;
      }

      try {
         if (!this.usable.test(downloaded)) {
            this.log.log(Level.SEVERE, "Downloaded game engine is not a jar with the engine: " + this.url);
            return false;
         }

         try {
            Files.move(downloaded, jar, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException | FileAlreadyExistsException e) {
            Files.move(downloaded, jar, StandardCopyOption.REPLACE_EXISTING);
         }

         this.log.log(Level.INFO, "Game engine saved from " + this.url);
         return true;
      } catch (IOException e) {
         this.log.log(Level.SEVERE, "Error while saving game engine in " + jar, e);
         return false;
      } finally {
         try {
            Files.deleteIfExists(downloaded);
         } catch (IOException var16) {
         }
      }
   }

   private static Sdk brandSdk(Project project, String sdkName) {
      Sdk sdk = ProjectRootManager.getInstance(project).getProjectSdk();
      return sdk != null && sdk.getName().equals(sdkName) ? sdk : null;
   }

   static void replaceRoot(SdkModificator modificator, VirtualFile root) {
      modificator.removeRoot(root, OrderRootType.CLASSES);
      modificator.addRoot(root, OrderRootType.CLASSES);
      modificator.commitChanges();
   }

   static final class DownloadTask extends Backgroundable {
      private final Predicate<ProgressIndicator> work;
      private final Runnable onSaved;
      private final Runnable onFinished;
      private volatile boolean saved;

      DownloadTask(Project project, String title, Predicate<ProgressIndicator> work, Runnable onSaved, Runnable onFinished) {
         super(project, title, true);
         this.work = work;
         this.onSaved = onSaved;
         this.onFinished = onFinished;
      }

      public void run(ProgressIndicator indicator) {
         this.saved = this.work.test(indicator);
      }

      public void onSuccess() {
         if (this.saved) {
            this.onSaved.run();
         }
      }

      public void onFinished() {
         this.onFinished.run();
      }
   }

   interface Effects {
      void putRoot(Path var1);

      void inBackground(Predicate<ProgressIndicator> var1, Runnable var2, Runnable var3);
   }

   interface Fetch {
      Path fetch(String var1, Path var2, ProgressIndicator var3);
   }

   private record Platform(Project project, String sdkName, Logger log) implements GameEngineSdk.Effects {
      @Override
      public void putRoot(Path jar) {
         ApplicationManager.getApplication().invokeLater(() -> {
            try {
               if (this.project.isDisposed()) {
                  return;
               }

               Sdk sdk = GameEngineSdk.brandSdk(this.project, this.sdkName);
               VirtualFile file = sdk == null ? null : VfsLookup.refreshAndFind(jar);
               VirtualFile root = file == null ? null : JarFileSystem.getInstance().getJarRootForLocalFile(file);
               if (root == null) {
                  this.log.log(Level.INFO, "Game engine root not added: no brand SDK or no jar at " + jar);
                  return;
               }

               ApplicationManager.getApplication().runWriteAction(() -> GameEngineSdk.replaceRoot(sdk.getSdkModificator(), root));
               this.log.log(Level.INFO, "Game engine root is in " + this.sdkName);
            } catch (Exception failure) {
               Failures.logUnlessCancelled(this.log, "Error while adding the game engine root", failure);
            }
         }, PluginUnload.EXPIRED);
      }

      @Override
      public void inBackground(Predicate<ProgressIndicator> work, Runnable onSaved, Runnable onFinished) {
         String title = ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString("game.engine.download");
         ProgressManager.getInstance().run(new GameEngineSdk.DownloadTask(this.project, title, work, onSaved, onFinished));
      }
   }
}
