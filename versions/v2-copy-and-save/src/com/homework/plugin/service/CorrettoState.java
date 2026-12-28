package com.homework.plugin.service;

import com.homework.plugin.util.Failures;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.projectRoots.ProjectJdkTable;
import com.intellij.openapi.projectRoots.Sdk;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

final class CorrettoState {
   static final String NATIVE_OFFER_MUTED = "com.homework.plugin.jdk.nativeOffer.doNotRemind";
   static final String RETIRED = "com.homework.plugin.jdk.retired";
   static final String LAST_BRAND_HOME = "com.homework.plugin.jdk.lastBrandHome";
   static final String SDK_TABLE = "options/jdk.table.xml";
   static final long SDK_TABLE_MAX_BYTES = 33554432L;
   private static final AtomicBoolean swept = new AtomicBoolean();
   private static final CorrettoState.Store APPLICATION = new CorrettoState.Store() {
      @Override
      public String value(String key) {
         return PropertiesComponent.getInstance().getValue(key);
      }

      @Override
      public void setValue(String key, String value) {
         PropertiesComponent.getInstance().setValue(key, value);
      }

      @Override
      public List<String> list(String key) {
         return PropertiesComponent.getInstance().getList(key);
      }

      @Override
      public void setList(String key, List<String> list) {
         PropertiesComponent.getInstance().setList(key, list);
      }
   };
   private static final CorrettoState.Platform IN_WORK = new CorrettoState.Platform() {
      @Override
      public CorrettoState.Store store() {
         return CorrettoState.APPLICATION;
      }

      @Override
      public List<CorrettoState.Entry> table() {
         return CorrettoState.entriesOf(ProjectJdkTable.getInstance().getAllJdks());
      }

      @Override
      public Path configDir() {
         return PathManager.getConfigDir();
      }

      @Override
      public void inBackground(Runnable work) {
         ApplicationManager.getApplication().executeOnPooledThread(work);
      }
   };
   static final String SKIPPED_BY_COURSE = "com.homework.plugin.jdk.skippedByCourse";

   private CorrettoState() {
   }

   static boolean nativeOfferMuted() {
      return PropertiesComponent.getInstance().getBoolean("com.homework.plugin.jdk.nativeOffer.doNotRemind", false);
   }

   static void setNativeOfferMuted(boolean muted) {
      PropertiesComponent.getInstance().setValue("com.homework.plugin.jdk.nativeOffer.doNotRemind", muted);
   }

   static String lastBrandHome() {
      return lastBrandHome(APPLICATION);
   }

   static String lastBrandHome(CorrettoState.Store store) {
      return store.value("com.homework.plugin.jdk.lastBrandHome");
   }

   static void rememberBrandHome(String home) {
      rememberBrandHome(APPLICATION, home);
   }

   static void rememberBrandHome(CorrettoState.Store store, String home) {
      if (home != null && !home.isBlank() && !home.equals(lastBrandHome(store))) {
         store.setValue("com.homework.plugin.jdk.lastBrandHome", home);
      }
   }

   static String brandHome(Collection<CorrettoState.Entry> table, String brandName) {
      if (brandName == null) {
         return null;
      }

      for (CorrettoState.Entry entry : table) {
         if (brandName.equals(entry.name()) && entry.home() != null && !entry.home().isBlank()) {
            return entry.home();
         }
      }

      return null;
   }

   static List<String> retired(CorrettoState.Store store) {
      List<String> list = store.list("com.homework.plugin.jdk.retired");
      return list == null ? List.of() : List.copyOf(list);
   }

   static void retire(CorrettoChoice.Os os, Path sdks, String oldHome, Path freshHome, Logger log) {
      retire(APPLICATION, os, sdks, oldHome, freshHome, log);
   }

   static synchronized void retire(CorrettoState.Store store, CorrettoChoice.Os os, Path sdks, String oldHome, Path freshHome, Logger log) {
      Path dir = CorrettoChoice.retiredDir(os, sdks, oldHome, freshHome);
      if (dir != null) {
         List<String> list = new ArrayList<>(retired(store));
         if (!list.contains(dir.toString())) {
            list.add(dir.toString());
            store.setList("com.homework.plugin.jdk.retired", list);
            log.log(Level.INFO, "Previous JDK " + dir + " will be removed in a later IDE session if no SDK of the IDEs on this computer points to it");
         }
      }
   }

   static synchronized void forget(CorrettoState.Store store, Collection<String> entries) {
      if (!entries.isEmpty()) {
         List<String> list = new ArrayList<>(retired(store));
         if (list.removeAll(entries)) {
            store.setList("com.homework.plugin.jdk.retired", list);
         }
      }
   }

   static void sweepOnce(Supplier<Path> sdks, String brandName, Logger log) {
      sweepOnce(IN_WORK, sdks, brandName, log);
   }

   static void sweepOnce(CorrettoState.Platform platform, Supplier<Path> sdks, String brandName, Logger log) {
      sweepOnce(swept, platform, sdks, CorrettoChoice.Machine.current().os(), brandName, System.getProperty("user.home"), log);
   }

   static void sweepOnce(
      AtomicBoolean session, CorrettoState.Platform platform, Supplier<Path> sdks, CorrettoChoice.Os os, String brandName, String userHome, Logger log
   ) {
      if (session.compareAndSet(false, true)) {
         CorrettoState.Store store = platform.store();
         List<CorrettoState.Entry> table = platform.table();
         rememberBrandHome(store, brandHome(table, brandName));
         Path root = sdks.get();
         List<String> retired = retired(store);
         List<String> homes = new ArrayList<>();

         for (CorrettoState.Entry entry : table) {
            homes.add(entry.home());
         }

         platform.inBackground(() -> {
            try {
               forget(store, CorrettoInstaller.sweep(os, root, retired, homes, machineTables(platform.configDir()), userHome, System.currentTimeMillis(), log));
            } catch (Exception failure) {
               Failures.logUnlessCancelled(log, "Error while removing JDK setup leftovers", failure);
            }
         });
      }
   }

   static List<String> machineTables(Path configDir) {
      return sdkTables(configDir == null ? null : configDir.toAbsolutePath().normalize().getParent());
   }

   static List<String> sdkTables(Path configs) {
      if (configs == null || Files.notExists(configs)) {
         return List.of();
      }

      if (!Files.exists(configs)) {
         return null;
      }

      if (!Files.isDirectory(configs)) {
         return List.of();
      }

      List<String> texts = new ArrayList<>();

      try (Stream<Path> children = Files.list(configs)) {
         for (Path child : children.toList()) {
            Path table = child.resolve("options/jdk.table.xml");
            if (Files.isDirectory(child) && !Files.notExists(table)) {
               if (!Files.isRegularFile(table) || Files.size(table) > 33554432L) {
                  return null;
               }

               texts.add(Files.readString(table, StandardCharsets.UTF_8));
            }
         }

         return texts;
      } catch (IOException | UncheckedIOException | SecurityException e) {
         return null;
      }
   }

   static List<CorrettoState.Entry> entriesOf(Sdk[] sdks) {
      List<CorrettoState.Entry> entries = new ArrayList<>();

      for (Sdk sdk : sdks) {
         entries.add(new CorrettoState.Entry(sdk.getName(), sdk.getHomePath()));
      }

      return entries;
   }

   static boolean skippedByCourse() {
      return PropertiesComponent.getInstance().getBoolean("com.homework.plugin.jdk.skippedByCourse", false);
   }

   static void setSkippedByCourse(boolean skipped) {
      PropertiesComponent.getInstance().setValue("com.homework.plugin.jdk.skippedByCourse", skipped);
   }

   record Entry(String name, String home) {
   }

   interface Platform {
      CorrettoState.Store store();

      List<CorrettoState.Entry> table();

      Path configDir();

      void inBackground(Runnable var1);
   }

   interface Store {
      String value(String var1);

      void setValue(String var1, String var2);

      List<String> list(String var1);

      void setList(String var1, List<String> var2);
   }
}
