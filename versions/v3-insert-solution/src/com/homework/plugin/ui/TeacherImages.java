package com.homework.plugin.ui;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.service.shared.PlatformAddressService;
import com.homework.plugin.task.Teacher;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;

public final class TeacherImages {
   private static final int CARD_SIZE = 48;
   private static final int PREVIEW_WIDTH = 81;
   private static final int PREVIEW_HEIGHT = 80;
   private static final int CONNECT_TIMEOUT_MILLIS = 5000;
   private static final int READ_TIMEOUT_MILLIS = 10000;
   private static final Semaphore PARALLEL = new Semaphore(3);
   private static final Map<Teacher, BaseMultiResolutionImage> CARD = new ConcurrentHashMap<>();
   private static final Map<Teacher, BaseMultiResolutionImage> CARD_LOCKED = new ConcurrentHashMap<>();
   private static final Map<Teacher, BaseMultiResolutionImage> PREVIEW = new ConcurrentHashMap<>();
   private static final Map<Teacher, TeacherImages.Attempt> ATTEMPTS = new ConcurrentHashMap<>();
   private static final AtomicBoolean REPAINT_SCHEDULED = new AtomicBoolean();
   private static final AtomicInteger FACES_GENERATION = new AtomicInteger();

   public static int facesGeneration() {
      return FACES_GENERATION.get();
   }

   private TeacherImages() {
   }

   public static BaseMultiResolutionImage cardImage(Teacher teacher, boolean locked) {
      if (teacher == null) {
         return null;
      } else {
         return locked ? CARD_LOCKED.get(teacher) : CARD.get(teacher);
      }
   }

   public static BaseMultiResolutionImage previewImage(Teacher teacher) {
      return teacher == null ? null : PREVIEW.get(teacher);
   }

   public static void request(Teacher teacher) {
      if (TeacherImageSource.isFetchable(teacher) && !CARD.containsKey(teacher)) {
         TeacherImages.Attempt previous = ATTEMPTS.get(teacher);
         long now = System.currentTimeMillis();
         if (TeacherFetchPolicy.shouldFetch(previous == null ? null : previous.outcome(), previous == null ? 0L : previous.at(), now)) {
            ATTEMPTS.put(teacher, new TeacherImages.Attempt(TeacherFetchPolicy.Outcome.FAILED, now));
            ApplicationManager.getApplication().executeOnPooledThread(() -> load(teacher));
         }
      }
   }

   private static void load(Teacher teacher) {
      Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

      try {
         BufferedImage origin = fromDisk(teacher);
         if (origin == null) {
            origin = fromNetwork(teacher, log);
         }

         if (origin == null) {
            return;
         }

         publish(teacher, origin);
         ATTEMPTS.put(teacher, new TeacherImages.Attempt(TeacherFetchPolicy.Outcome.LOADED, System.currentTimeMillis()));
         scheduleRepaint();
      } catch (Throwable t) {
         log.log(Level.WARNING, "Teacher image failed for " + teacher, t);
      }
   }

   private static void publish(Teacher teacher, BufferedImage origin) {
      CARD.put(teacher, scaled(origin, 48, 48));
      PREVIEW.put(teacher, scaled(origin, 81, 80));
      BufferedImage gray = LockedImage.of(origin);
      if (gray != null) {
         CARD_LOCKED.put(teacher, scaled(gray, 48, 48));
      }

      PluginImageUtil.forgetTaskCardImages(teacher);
      FACES_GENERATION.incrementAndGet();
   }

   private static BaseMultiResolutionImage scaled(BufferedImage origin, int width, int height) {
      return (BaseMultiResolutionImage)PluginImageUtil.getMultiResolutionImage(origin, width, height);
   }

   private static BufferedImage fromDisk(Teacher teacher) {
      Path file = cacheFile(teacher);
      if (file != null && Files.isRegularFile(file)) {
         try (InputStream stream = Files.newInputStream(file)) {
            return ImageIO.read(stream);
         } catch (Exception e) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static BufferedImage fromNetwork(Teacher teacher, Logger log) throws Exception {
      String url = TeacherImageSource.remoteUrl(teacher, baseUrl());
      if (url == null) {
         return null;
      }

      PARALLEL.acquire();

      try {
         URLConnection connection = URI.create(url).toURL().openConnection();
         connection.setConnectTimeout(5000);
         connection.setReadTimeout(10000);

         BufferedImage image;
         try (InputStream stream = connection.getInputStream()) {
            image = ImageIO.read(stream);
         }

         if (image == null) {
            remember(teacher, TeacherFetchPolicy.Outcome.ABSENT, log, "no image behind the url");
            return null;
         } else {
            toDisk(teacher, image);
            return image;
         }
      } catch (FileNotFoundException absent) {
         remember(teacher, TeacherFetchPolicy.Outcome.ABSENT, log, "server has no such image");
         return null;
      } catch (IOException network) {
         remember(teacher, TeacherFetchPolicy.Outcome.FAILED, log, network.toString());
         return null;
      } finally {
         PARALLEL.release();
      }
   }

   private static void remember(Teacher teacher, TeacherFetchPolicy.Outcome outcome, Logger log, String reason) {
      TeacherImages.Attempt previous = ATTEMPTS.get(teacher);
      boolean firstTime = previous == null || previous.outcome() != outcome;
      ATTEMPTS.put(teacher, new TeacherImages.Attempt(outcome, System.currentTimeMillis()));
      if (firstTime) {
         log.log(Level.INFO, "Teacher image " + outcome + " for " + teacher + ": " + reason);
      }
   }

   private static void toDisk(Teacher teacher, BufferedImage image) {
      Path file = cacheFile(teacher);
      if (file != null) {
         Path temporary = null;

         try {
            Files.createDirectories(file.getParent());
            temporary = Files.createTempFile(file.getParent(), teacher.name().toLowerCase(Locale.ROOT), ".part");
            ImageIO.write(image, "png", temporary.toFile());
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
         } catch (Exception e) {
            if (temporary != null) {
               try {
                  Files.deleteIfExists(temporary);
               } catch (Exception var6) {
               }
            }
         }
      }
   }

   private static Path cacheFile(Teacher teacher) {
      String name = TeacherImageSource.cacheName(teacher);
      if (name == null) {
         return null;
      }

      try {
         String directory = ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).getTeacherIconsPathAsString();
         return Path.of(directory, name + ".png");
      } catch (Throwable t) {
         return null;
      }
   }

   private static String baseUrl() {
      try {
         return ((PlatformAddressService)ApplicationManager.getApplication().getService(PlatformAddressService.class)).baseUrl();
      } catch (Throwable t) {
         return null;
      }
   }

   private static void scheduleRepaint() {
      if (REPAINT_SCHEDULED.compareAndSet(false, true)) {
         ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
               Thread.sleep(1500L);
            } catch (InterruptedException interrupted) {
               Thread.currentThread().interrupt();
               REPAINT_SCHEDULED.set(false);
               return;
            }

            repaintTree();
         });
      }
   }

   private static void repaintTree() {
      ApplicationManager.getApplication().invokeLater(() -> {
         try {
            ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).notifyTaskFiltersApplied();
         } catch (Throwable var4) {
         } finally {
            REPAINT_SCHEDULED.set(false);
         }
      }, PluginUnload.EXPIRED);
   }

   public static void forgetEverything() {
      FACES_GENERATION.incrementAndGet();
      CARD.clear();
      CARD_LOCKED.clear();
      PREVIEW.clear();
      ATTEMPTS.clear();
   }

   private record Attempt(TeacherFetchPolicy.Outcome outcome, long at) {
   }
}
