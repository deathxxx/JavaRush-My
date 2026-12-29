package com.homework.plugin.ui;

import com.homework.plugin.client.ServerEnum;
import com.homework.plugin.client.dto.PremiumRequired;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.log.PluginLog;
import com.homework.plugin.service.PluginProjectService;
import com.homework.plugin.service.UIRepaintService;
import com.homework.plugin.task.Complexity;
import com.homework.plugin.task.TaskStatus;
import com.homework.plugin.task.Teacher;
import com.homework.plugin.util.PluginConstants;
import com.homework.plugin.visualtree.TaskCardFace;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.util.IconLoader;
import com.intellij.util.IconUtil;
import com.intellij.util.ResourceUtil;
import com.intellij.util.ui.ImageUtil;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import org.apache.commons.io.FilenameUtils;

public class PluginImageUtil {
   public static final List<Double> SCALE_VARIANTS = new ArrayList<>(Arrays.asList(0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0, 2.5, 3.0, 3.5, 4.0));
   public static final List<String> SCALE_VARIANTS_STRINGS = new ArrayList<>(
      Arrays.asList("0_5", "0_75", "1", "1_25", "1_5", "1_75", "2", "2_5", "3", "3_5", "4")
   );
   public static final int SCALE_DEFAULT_INDEX = 2;
   private static final int IMAGE_CONNECT_TIMEOUT_MILLIS = 5000;
   private static final int IMAGE_READ_TIMEOUT_MILLIS = 10000;
   static final int SVG_BOX = 256;
   private static final Map<TaskCardImageKey, BaseMultiResolutionImage> CARD_COMPOSITES = new ConcurrentHashMap<>();

   public static void preloadNorthPanelImages() {
      try {
         getNorthPanelLogo();
         getUserAvatar();
         getTaskNorthPanelIcon();
         getChangeTaskButton();
         getRunButton();
         getDebugButton();
         getValidateButton();
         getCorrectButton();
         getPublishButton();
         getAnalyzeButton();
         getHelpButton();
         getSettingsOptions();
         getDayNightToggleButtonBg();
         getDayNightToggleButton();
         getDayNightToggleButtonMoon();
         getDayNightToggleButtonSun();
      } catch (Throwable t) {
         Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
         log.log(Level.WARNING, "Не удалось прогреть картинки северной панели", t);
      }
   }

   public static void preloadTaskCardImages() {
      try {
         for (Teacher teacher : Teacher.values()) {
            if (TeacherImageSource.inResources(teacher)) {
               PluginImageUtil.Images.TaskCard.getTeacher(teacher, false);
               PluginImageUtil.Images.TaskCard.getTeacher(teacher, true);
            }
         }

         for (TaskStatus status : TaskStatus.values()) {
            PluginImageUtil.Images.TaskCard.getStatus(status);
         }

         PluginImageUtil.Images.TaskCard.getFilledStar();
         PluginImageUtil.Images.TaskCard.getNonFilledStar();
         PluginImageUtil.Images.TaskCard.getHalfFilledStar();
      } catch (Throwable t) {
         Logger log = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
         log.log(Level.WARNING, "Не удалось прогреть картинки карточек задач", t);
      }
   }

   public static String downloadImageFromUrl(String stringUrl, String dest, String fileName) {
      if (!dest.endsWith(PluginConstants.PATH_SEPARATOR)) {
         dest = dest + PluginConstants.PATH_SEPARATOR;
      }

      if (!fileName.contains(".")) {
         fileName = fileName + ".png";
      }

      try {
         byte[] bytes = readBounded(stringUrl);
         BufferedImage image = stringUrl.endsWith(".svg") ? addWhiteBgToSVG(convertSVGToPNG(bytes)) : ImageIO.read(new ByteArrayInputStream(bytes));
         if (!Files.exists(Path.of(dest + fileName))) {
            Files.createDirectories(Path.of(dest));
            Files.createFile(Path.of(dest + fileName));
         }

         String filePath = dest + fileName;
         ByteArrayOutputStream os = new ByteArrayOutputStream();
         ImageIO.write(image, FilenameUtils.getExtension(fileName), os);
         InputStream imageStream = new ByteArrayInputStream(os.toByteArray());
         Files.copy(imageStream, Path.of(filePath), StandardCopyOption.REPLACE_EXISTING);
      } catch (Exception e) {
         Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
         LOG.log(Level.SEVERE, "Error while downloading image from url " + stringUrl, e);
         return null;
      }

      return dest + fileName;
   }

   public static void downloadAndSaveUserAvatar(String url) {
      if (url != null) {
         String destination = ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).getAvatarPathAsString();
         String avatarPath = downloadImageFromUrl(url, destination, "origin.png");
         if (avatarPath != null) {
            try {
               PluginProjectService projectService = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
               BufferedImage originAvatar = ImageIO.read(new File(avatarPath));

               for (int i = 0; i < SCALE_VARIANTS.size(); i++) {
                  String fileName = SCALE_VARIANTS_STRINGS.get(i) + ".png";
                  Image image = ImageUtil.scaleImage(originAvatar, (int)Math.round(30.0 * SCALE_VARIANTS.get(i)), (int)Math.round(30.0 * SCALE_VARIANTS.get(i)));
                  if (Files.exists(Path.of(projectService.getAvatarPathAsString() + fileName))) {
                     Files.delete(Path.of(projectService.getAvatarPathAsString() + fileName));
                  }

                  Files.createFile(Path.of(projectService.getAvatarPathAsString() + fileName));
                  ImageIO.write(ImageUtil.toBufferedImage(image), "png", new File(FilenameUtils.concat(projectService.getAvatarPathAsString(), fileName)));
               }

               for (int i = 0; i < SCALE_VARIANTS.size(); i++) {
                  String fileName = SCALE_VARIANTS_STRINGS.get(i) + ".png";
                  Image bigAvatar = ImageUtil.scaleImage(
                     originAvatar, (int)Math.round(64.0 * SCALE_VARIANTS.get(i)), (int)Math.round(64.0 * SCALE_VARIANTS.get(i))
                  );
                  if (Files.exists(Path.of(projectService.getBigAvatarPathAsString() + fileName))) {
                     Files.delete(Path.of(projectService.getBigAvatarPathAsString() + fileName));
                  }

                  Files.createDirectories(Path.of(projectService.getBigAvatarPathAsString()));
                  Files.createFile(Path.of(projectService.getBigAvatarPathAsString() + fileName));
                  ImageIO.write(
                     ImageUtil.toBufferedImage(bigAvatar), "png", new File(FilenameUtils.concat(projectService.getBigAvatarPathAsString(), fileName))
                  );
               }

               PluginImageUtil.AvatarCache.invalidate();
               refreshUserAvatar();
            } catch (IOException e) {
               Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
               LOG.log(Level.SEVERE, "Error while creating avatar image variants ", e);
            }
         }
      }
   }

   private static byte[] readBounded(String url) throws IOException {
      URLConnection connection = URI.create(url).toURL().openConnection();
      connection.setConnectTimeout(5000);
      connection.setReadTimeout(10000);

      try (InputStream stream = connection.getInputStream()) {
         return stream.readAllBytes();
      }
   }

   public static BufferedImage convertSVGToPNG(byte[] svg) throws IOException {
      Path temp = Files.createTempFile("jr-svg-", ".svg");

      try {
         Files.write(temp, svg);
         Icon icon = IconLoader.findIcon(temp.toUri().toURL(), false);
         if (icon != null && icon.getIconWidth() > 0 && icon.getIconHeight() > 0) {
            int[] fit = fitInto(icon.getIconWidth(), icon.getIconHeight(), 256);
            Icon scaled = IconUtil.scale(icon, null, fit[4] / 1000000.0F);
            BufferedImage image = new BufferedImage(256, 256, 2);
            Graphics2D graphics = image.createGraphics();

            try {
               graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
               scaled.paintIcon(null, graphics, fit[2], fit[3]);
            } finally {
               graphics.dispose();
            }

            return image;
         } else {
            throw new IOException("SVG is not rendered by the IDE");
         }
      } finally {
         Files.deleteIfExists(temp);
      }
   }

   static int[] fitInto(int width, int height, int box) {
      double scale = (double)box / Math.max(width, height);
      int w = (int)Math.round(width * scale);
      int h = (int)Math.round(height * scale);
      return new int[]{w, h, (box - w) / 2, (box - h) / 2, (int)Math.round(scale * 1000000.0)};
   }

   public static BufferedImage addWhiteBgToSVG(BufferedImage svg) {
      BufferedImage bufferedImage = new BufferedImage(svg.getWidth(), svg.getHeight(), 2);
      Graphics graphics = bufferedImage.getGraphics();
      graphics.setColor(Color.WHITE);
      graphics.fillRect(0, 0, bufferedImage.getWidth() - 1, bufferedImage.getHeight() - 1);
      graphics.drawImage(svg, 0, 0, null);
      return bufferedImage;
   }

   private static String avatarCacheKey() {
      try {
         return ((PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class)).getAvatarPathAsString();
      } catch (Throwable t) {
         return null;
      }
   }

   public static Image getUserAvatar() {
      Image cached = PluginImageUtil.AvatarCache.small(avatarCacheKey());
      return cached != null ? cached : new BufferedImage(1, 1, 5);
   }

   public static Image getUserBigAvatar() {
      Image cached = PluginImageUtil.AvatarCache.big(avatarCacheKey());
      return cached != null ? cached : new BufferedImage(1, 1, 5);
   }

   public static void refreshUserAvatar() {
      ((UIRepaintService)ApplicationManager.getApplication().getService(UIRepaintService.class)).repaintUserAvatar();
   }

   public static Image createDotImage(int width, int height, Color color, int dotSize) {
      BufferedImage resultImage = ImageUtil.createImage(width, height, 2);
      Graphics2D graphics = (Graphics2D)resultImage.getGraphics();
      java.awt.geom.Ellipse2D.Double circle = new java.awt.geom.Ellipse2D.Double(width / 2 - dotSize / 2, height / 2 - dotSize / 2, dotSize, dotSize);
      graphics.setColor(color);
      graphics.fill(circle);
      graphics.dispose();
      return getMultiResolutionImage(resultImage, width, height);
   }

   public static Image getMultiResolutionImage(Image image, int baseWidth, int baseHeight) {
      List<Image> variants = new ArrayList<>();

      for (int i = 0; i < SCALE_VARIANTS.size(); i++) {
         double scale = SCALE_VARIANTS.get(i);
         variants.add(ImageUtil.scaleImage(image, (int)(baseWidth * scale), (int)(baseHeight * scale)));
      }

      return new BaseMultiResolutionImage(2, variants.toArray(new Image[0]));
   }

   public static Image createCircleImage(Image image) {
      if (!(image instanceof BaseMultiResolutionImage)) {
         return ImageUtil.createCircleImage(ImageUtil.toBufferedImage(image));
      }

      List<Image> circleImageVariants = new ArrayList<>();

      for (Image resolutionVariant : ((BaseMultiResolutionImage)image).getResolutionVariants()) {
         circleImageVariants.add(ImageUtil.createCircleImage(ImageUtil.toBufferedImage(resolutionVariant)));
      }

      return new BaseMultiResolutionImage(2, circleImageVariants.toArray(new Image[0]));
   }

   public static BaseMultiResolutionImage getTaskCardTeacherImageWithStatusAndRating(
      Teacher teacher, TaskStatus taskStatus, double taskRating, PremiumRequired premiumRequired
   ) {
      TaskCardImageKey key = TaskCardImageKey.of(teacher, taskStatus, taskRating, premiumRequired);
      BaseMultiResolutionImage ready = CARD_COMPOSITES.get(key);
      if (ready != null) {
         return ready;
      }

      BaseMultiResolutionImage built = buildTaskCardImage(teacher, taskStatus, taskRating, premiumRequired);
      CARD_COMPOSITES.put(key, built);
      return built;
   }

   public static BaseMultiResolutionImage getTaskCardStatus(TaskStatus taskStatus, PremiumRequired premiumRequired) {
      return PluginImageUtil.Images.TaskCard.getStatus(PremiumRequired.isTaskLocked(premiumRequired) ? TaskStatus.DISABLED : taskStatus);
   }

   public static void forgetTaskCardImages(Teacher teacher) {
      if (teacher == null) {
         CARD_COMPOSITES.clear();
      } else {
         CARD_COMPOSITES.keySet().removeIf(key -> key.teacher() == teacher);
      }
   }

   private static BaseMultiResolutionImage buildTaskCardImage(Teacher teacher, TaskStatus taskStatus, double taskRating, PremiumRequired premiumRequired) {
      BaseMultiResolutionImage teacherImage = PluginImageUtil.Images.TaskCard.getTeacher(teacher, TaskCardFace.faded(taskStatus));
      if (PremiumRequired.isTaskLocked(premiumRequired)) {
         taskStatus = TaskStatus.DISABLED;
      }

      return addRatingStarsToMultiResolutionImage(teacherImage, taskRating, 3, 2, 1);
   }

   public static Image combineTeacherAndStatusImages(Image teacherImage, Image statusImage) {
      if (statusImage instanceof PluginMultiResolutionImage pluginStatusImage) {
         Image light = combineTeacherAndStatusImages(teacherImage, pluginStatusImage.getDefaultImg());
         Image dark = combineTeacherAndStatusImages(teacherImage, pluginStatusImage.getDarkImg());
         if (light instanceof BaseMultiResolutionImage && dark instanceof BaseMultiResolutionImage) {
            return new PluginMultiResolutionImage(2, (BaseMultiResolutionImage)light, (BaseMultiResolutionImage)dark);
         }
      }

      if (teacherImage instanceof BaseMultiResolutionImage && statusImage instanceof BaseMultiResolutionImage) {
         List<Image> teacherImageVariants = ((BaseMultiResolutionImage)teacherImage).getResolutionVariants();
         List<Image> statusImageVariants = ((BaseMultiResolutionImage)statusImage).getResolutionVariants();
         List<Image> resultVariants = new ArrayList<>();

         for (int i = 0; i < teacherImageVariants.size(); i++) {
            resultVariants.add(combineTeacherAndStatusImages(teacherImageVariants.get(i), statusImageVariants.get(i)));
         }

         return new BaseMultiResolutionImage(2, resultVariants.toArray(new Image[0]));
      } else {
         BufferedImage teacherBufferedImage = ImageUtil.toBufferedImage(teacherImage);
         BufferedImage statusBufferedImage = ImageUtil.toBufferedImage(statusImage);
         BufferedImage resultImage = new BufferedImage(teacherBufferedImage.getWidth(), teacherBufferedImage.getHeight(), 2);
         Graphics graphics = resultImage.getGraphics();
         int statusImgX = teacherBufferedImage.getWidth() - statusBufferedImage.getWidth();
         int statusImgY = teacherBufferedImage.getHeight() - statusBufferedImage.getHeight();
         graphics.drawImage(teacherBufferedImage, 0, 0, null);
         graphics.drawImage(statusBufferedImage, statusImgX, statusImgY, null);
         graphics.dispose();
         return resultImage;
      }
   }

   public static BaseMultiResolutionImage addRatingStarsToMultiResolutionImage(
      BaseMultiResolutionImage teacherImage, double rating, int starsOffsetX, int starsOffsetY, int starsInterval
   ) {
      if (teacherImage instanceof PluginMultiResolutionImage pluginTeacherImage) {
         BaseMultiResolutionImage light = addRatingStarsToMultiResolutionImage(
            pluginTeacherImage.getDefaultImg(), rating, starsOffsetX, starsOffsetY, starsInterval
         );
         BaseMultiResolutionImage dark = addRatingStarsToMultiResolutionImage(
            pluginTeacherImage.getDarkImg(), rating, starsOffsetX, starsOffsetY, starsInterval
         );
         return new PluginMultiResolutionImage(2, light, dark);
      } else {
         BaseMultiResolutionImage nonFilledStar = PluginImageUtil.Images.TaskCard.getNonFilledStar();
         BaseMultiResolutionImage filledStar = PluginImageUtil.Images.TaskCard.getFilledStar();
         BaseMultiResolutionImage halfFilledStar = PluginImageUtil.Images.TaskCard.getHalfFilledStar();
         List<Image> resultVariants = new ArrayList<>();

         for (int i = 0; i < SCALE_VARIANTS.size(); i++) {
            resultVariants.add(
               getRatingStarsWithCard(
                  teacherImage.getResolutionVariants().get(i),
                  nonFilledStar.getResolutionVariants().get(i),
                  filledStar.getResolutionVariants().get(i),
                  halfFilledStar.getResolutionVariants().get(i),
                  rating,
                  (int)Math.round(starsOffsetX * SCALE_VARIANTS.get(i)),
                  (int)Math.round(starsOffsetY * SCALE_VARIANTS.get(i)),
                  (int)Math.round(starsInterval * SCALE_VARIANTS.get(i))
               )
            );
         }

         return new BaseMultiResolutionImage(2, resultVariants.toArray(new Image[0]));
      }
   }

   private static Image getRatingStarsWithCard(
      Image teacherImage, Image nonFilledStar, Image filledStar, Image halfFilledStar, double rating, int starsOffsetX, int starsOffsetY, int starsInterval
   ) {
      BufferedImage bufferedTeacherImage = ImageUtil.toBufferedImage(teacherImage);
      BufferedImage nonFilledStarImage = ImageUtil.toBufferedImage(nonFilledStar);
      BufferedImage filledStarImage = ImageUtil.toBufferedImage(filledStar);
      BufferedImage halfFilledStarImage = ImageUtil.toBufferedImage(halfFilledStar);
      BufferedImage ratingImage = new BufferedImage(bufferedTeacherImage.getWidth(), filledStarImage.getHeight() + starsOffsetY, 2);
      Graphics ratingImageGraphics = ratingImage.getGraphics();
      int positionX = 0;
      positionX += starsOffsetX;
      int positionY = 0;
      positionY += starsOffsetY;

      for (int i = 0; i < 5; i++) {
         BufferedImage starImage;
         if (rating >= 1.0) {
            starImage = filledStarImage;
         } else if (rating <= 0.0) {
            starImage = nonFilledStarImage;
         } else {
            starImage = halfFilledStarImage;
         }

         ratingImageGraphics.drawImage(starImage, positionX, positionY, null);
         rating--;
         positionX += starImage.getWidth() + starsInterval;
      }

      ratingImageGraphics.dispose();
      BufferedImage resultImage = new BufferedImage(
         bufferedTeacherImage.getWidth(), bufferedTeacherImage.getHeight() + filledStarImage.getHeight() + starsOffsetY, 2
      );
      Graphics graphics = resultImage.getGraphics();
      graphics.drawImage(teacherImage, 0, 0, null);
      graphics.drawImage(ratingImage, 0, bufferedTeacherImage.getHeight(), null);
      graphics.dispose();
      return resultImage;
   }

   public static Image getComplexityLabelMultiResolutionImage(Complexity complexity) {
      return PluginImageUtil.Images.TaskCard.getComplexity(complexity);
   }

   public static Image getDarkMatterTaskCard() {
      return PluginImageUtil.Images.TaskCard.getDarkMatter();
   }

   public static Image getTaskImgTaskCard() {
      return PluginImageUtil.Images.TaskCard.getTask();
   }

   public static Image getTaskPreviewDarkMatter() {
      return PluginImageUtil.Images.TaskPreview.getDarkMatter();
   }

   public static Image getTaskPreviewAverageAttempts() {
      return PluginImageUtil.Images.TaskPreview.getAverageAttempts();
   }

   public static Image getTaskPreviewTeacher(Teacher teacher) {
      return PluginImageUtil.Images.TaskPreview.getTeacher(teacher);
   }

   public static Image getTaskPreviewStatus(TaskStatus status) {
      return PluginImageUtil.Images.TaskPreview.getStatus(status);
   }

   public static Image getTaskPreviewTask() {
      return PluginImageUtil.Images.TaskPreview.getTask();
   }

   public static Image getTaskNorthPanelIcon() {
      return PluginImageUtil.Images.NorthPanel.getTask();
   }

   public static Image getTaskWithStatusNorthPanelIcon(TaskStatus status) {
      PluginMultiResolutionImage taskImg = PluginImageUtil.Images.NorthPanel.getTask();
      PluginMultiResolutionImage statusImg = PluginImageUtil.Images.NorthPanel.getStatus(status);
      BaseMultiResolutionImage combinedLight = (BaseMultiResolutionImage)combineTaskAndStatusImages(taskImg.getDefaultImg(), statusImg.getDefaultImg());
      BaseMultiResolutionImage combinedDark = (BaseMultiResolutionImage)combineTaskAndStatusImages(taskImg.getDarkImg(), statusImg.getDarkImg());
      return new PluginMultiResolutionImage(2, combinedLight, combinedDark);
   }

   public static Image combineTaskAndStatusImages(Image taskImage, Image statusImage) {
      if (taskImage instanceof BaseMultiResolutionImage && statusImage instanceof BaseMultiResolutionImage) {
         List<Image> teacherImageVariants = ((BaseMultiResolutionImage)taskImage).getResolutionVariants();
         List<Image> statusImageVariants = ((BaseMultiResolutionImage)statusImage).getResolutionVariants();
         List<Image> resultVariants = new ArrayList<>();

         for (int i = 0; i < teacherImageVariants.size(); i++) {
            resultVariants.add(combineTaskAndStatusImages(teacherImageVariants.get(i), statusImageVariants.get(i)));
         }

         return new BaseMultiResolutionImage(2, resultVariants.toArray(new Image[0]));
      } else {
         BufferedImage taskBufferedImage = ImageUtil.toBufferedImage(taskImage);
         BufferedImage statusBufferedImage = ImageUtil.toBufferedImage(statusImage);
         int xDelta = (int)Math.round(statusBufferedImage.getWidth() * 0.375);
         int yDelta = (int)Math.round(statusBufferedImage.getHeight() * 0.1875);
         BufferedImage resultImage = new BufferedImage(taskBufferedImage.getWidth() + xDelta, taskBufferedImage.getHeight() + yDelta, 2);
         Graphics graphics = resultImage.getGraphics();
         int statusImgX = resultImage.getWidth() - statusBufferedImage.getWidth();
         int statusImgY = resultImage.getHeight() - statusBufferedImage.getHeight();
         graphics.drawImage(taskBufferedImage, 0, 0, null);
         graphics.drawImage(statusBufferedImage, statusImgX, statusImgY, null);
         graphics.dispose();
         return resultImage;
      }
   }

   public static Image getValidateButton() {
      return PluginImageUtil.Images.NorthPanel.getValidate();
   }

   public static Image getCorrectButton() {
      return PluginImageUtil.Images.NorthPanel.getCorrect();
   }

   public static Image getHelpButton() {
      return PluginImageUtil.Images.NorthPanel.getHelp();
   }

   public static Image getRunButton() {
      return PluginImageUtil.Images.NorthPanel.getRun();
   }

   public static Image getDebugButton() {
      return PluginImageUtil.Images.NorthPanel.getDebug();
   }

   public static Image getAnalyzeButton() {
      return PluginImageUtil.Images.NorthPanel.getAnalyze();
   }

   public static Image getPublishButton() {
      return PluginImageUtil.Images.NorthPanel.getPublish();
   }

   public static Image getChangeTaskButton() {
      return PluginImageUtil.Images.NorthPanel.getChangeTask();
   }

   public static Image getDayNightToggleButtonBg() {
      return PluginImageUtil.Images.NorthPanel.getToggleButtonBg();
   }

   public static Image getDayNightToggleButton() {
      return PluginImageUtil.Images.NorthPanel.getToggleButton();
   }

   public static Image getDayNightToggleButtonMoon() {
      return PluginImageUtil.Images.NorthPanel.getMoon();
   }

   public static Image getDayNightToggleButtonSun() {
      return PluginImageUtil.Images.NorthPanel.getSun();
   }

   public static Image getNorthPanelLogo() {
      return PluginImageUtil.Images.NorthPanel.getLogo();
   }

   public static Image getSettingsToggleButton() {
      return PluginImageUtil.Images.Settings.getToggleButton();
   }

   public static Image getSettingsToggleTrueBg() {
      return PluginImageUtil.Images.Settings.getTrueBg();
   }

   public static Image getSettingsToggleFalseBg() {
      return PluginImageUtil.Images.Settings.getFalseBg();
   }

   public static Image getSettingsDropdownBg() {
      return PluginImageUtil.Images.Settings.getDropdownBg();
   }

   public static Image getSettingsDropdownArrow() {
      return PluginImageUtil.Images.Settings.getDropdownArrow();
   }

   public static Image getSettingsScoreImage() {
      return PluginImageUtil.Images.Settings.getScore();
   }

   public static Image getSettingsSubscription(MeProfile profile) {
      SubscriptionBadge badge = SubscriptionBadge.of(profile);
      switch (badge) {
         case NONE:
            return PluginImageUtil.Images.Settings.getNoSubscription();
         case PREMIUM_PRO:
            return PluginImageUtil.Images.Settings.getPremiumPro();
         case MENTOR:
            return PluginImageUtil.Images.Settings.getPremiumMentor();
         case MENTOR_PRO:
            return PluginImageUtil.Images.Settings.getMentorPro();
         case UNIV_BASE:
            return PluginImageUtil.Images.Settings.getUniversityBase();
         case UNIV_STANDARD:
            return PluginImageUtil.Images.Settings.getUniversityStandard();
         case UNIV_PRO:
            return PluginImageUtil.Images.Settings.getUniversityPro();
         default:
            return PluginImageUtil.Images.Settings.getPremium();
      }
   }

   public static Image getSettingsDarkMatter() {
      return PluginImageUtil.Images.Settings.getDarkMatter();
   }

   public static Image getSettingsUnread() {
      return PluginImageUtil.Images.Settings.getUnread();
   }

   public static Image getSettingsOptions() {
      return PluginImageUtil.Images.Settings.getOptions();
   }

   public static Image getTaskSolvedAttempts() {
      return PluginImageUtil.Images.TaskSolved.getAttempts();
   }

   public static Image getTaskSolvedAverageNumber() {
      return PluginImageUtil.Images.TaskSolved.getAverageNumber();
   }

   public static Image getTaskSolvedBetterThan() {
      return PluginImageUtil.Images.TaskSolved.getBetterThan();
   }

   public static Image getTaskSolvedDarkMatter() {
      return PluginImageUtil.Images.TaskSolved.getDarkMatter();
   }

   public static Image getTaskSolvedClose() {
      return PluginImageUtil.Images.TaskSolved.getClose();
   }

   public static Image getTaskSolvedProfessor() {
      return PluginImageUtil.Images.TaskSolved.getProfessor();
   }

   public static Image getLoginEye() {
      return PluginImageUtil.Images.Login.getEye();
   }

   public static Image getLoginLogo() {
      return PluginImageUtil.Images.Login.getLogo();
   }

   public static Image getValidationFailed() {
      return PluginImageUtil.Images.Validation.getFailed();
   }

   public static Image getValidationRequirementFailed() {
      return PluginImageUtil.Images.Validation.getRequirementFailed();
   }

   public static Image getValidationSuccess() {
      return PluginImageUtil.Images.Validation.getSuccess();
   }

   public static Image getValidationRequirementSuccess() {
      return PluginImageUtil.Images.Validation.getRequirementSuccess();
   }

   public static Image getTreeViewExpanded() {
      return PluginImageUtil.Images.TreeView.getExpanded();
   }

   public static Image getTreeViewCollapsed() {
      return PluginImageUtil.Images.TreeView.getCollapsed();
   }

   public static Image getTreeViewDirectory() {
      return PluginImageUtil.Images.TreeView.getDirectory();
   }

   public static Image getHelp() {
      return PluginImageUtil.Images.Help.getHelp();
   }

   public static Image getForum() {
      return PluginImageUtil.Images.Help.getForum();
   }

   public static Image getReset() {
      return PluginImageUtil.Images.Help.getReset();
   }

   private static final class AvatarCache {
      private static String userId;
      private static Image small;
      private static Image big;

      static synchronized Image small(String key) {
         if (!Objects.equals(userId, key)) {
            drop(key);
         }

         if (small == null) {
            small = build(false);
         }

         return small;
      }

      static synchronized Image big(String key) {
         if (!Objects.equals(userId, key)) {
            drop(key);
         }

         if (big == null) {
            big = build(true);
         }

         return big;
      }

      static synchronized void invalidate() {
         small = null;
         big = null;
      }

      private static void drop(String key) {
         userId = key;
         small = null;
         big = null;
      }

      private static Image build(boolean bigOne) {
         PluginProjectService projectService = (PluginProjectService)ApplicationManager.getApplication().getService(PluginProjectService.class);
         String directory = bigOne ? projectService.getBigAvatarPathAsString() : projectService.getAvatarPathAsString();
         String stub = bigOne ? "/icons/user-big-avatar-stub" : "/icons/user-avatar-stub";

         try {
            List<Image> variants = new ArrayList<>();

            for (int i = 0; i < PluginImageUtil.SCALE_VARIANTS_STRINGS.size(); i++) {
               String fileName = PluginImageUtil.SCALE_VARIANTS_STRINGS.get(i) + ".png";
               if (Files.exists(Path.of(directory + fileName))) {
                  variants.add(PluginImageUtil.createCircleImage(ImageIO.read(new File(directory + fileName))));
               } else {
                  variants.add(
                     PluginImageUtil.createCircleImage(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), stub, fileName)))
                  );
               }
            }

            return new BaseMultiResolutionImage(2, variants.toArray(new Image[0]));
         } catch (IOException e) {
            PluginLog.warning("Cannot build the " + (bigOne ? "big " : "") + "user avatar image", e);
            return null;
         }
      }
   }

   private static class Images {
      private static BaseMultiResolutionImage getMultiResolutionImage(String path) {
         List<Image> variants = new ArrayList<>();

         try {
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "0_5.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "0_75.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "1.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "1_25.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "1_5.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "1_75.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "2.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "2_5.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "3.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "3_5.png")));
            variants.add(ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, "4.png")));
            return new BaseMultiResolutionImage(2, variants.toArray(new Image[0]));
         } catch (IOException e) {
            Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
            LOG.log(Level.SEVERE, "Error retrieving MultiResolution Image from " + path, e);
            return new BaseMultiResolutionImage(2, variants.toArray(new Image[0]));
         }
      }

      private static Image getImage(String path, String fileName) {
         try {
            return ImageIO.read(ResourceUtil.getResourceAsStream(PluginImageUtil.class.getClassLoader(), path, fileName));
         } catch (IOException e) {
            Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
            LOG.log(Level.SEVERE, "Error retrieving Image from " + path, e);
            return new BufferedImage(16, 16, 2);
         }
      }

      private static class Help {
         private static final String PATH = "/icons/help";
         private static PluginMultiResolutionImage help = null;
         private static PluginMultiResolutionImage forum = null;
         private static PluginMultiResolutionImage reset = null;

         public static PluginMultiResolutionImage getHelp() {
            if (help == null) {
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/help/help/dark");
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/help/help/light");
               help = new PluginMultiResolutionImage(2, light, dark);
            }

            return help;
         }

         public static PluginMultiResolutionImage getForum() {
            if (forum == null) {
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/help/forum/dark");
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/help/forum/light");
               forum = new PluginMultiResolutionImage(2, light, dark);
            }

            return forum;
         }

         public static PluginMultiResolutionImage getReset() {
            if (reset == null) {
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/help/reset/dark");
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/help/reset/light");
               reset = new PluginMultiResolutionImage(2, light, dark);
            }

            return reset;
         }
      }

      private static class Login {
         private static final String PATH = "icons/login";
         private static BaseMultiResolutionImage eye = null;
         private static BaseMultiResolutionImage logo = null;

         public static BaseMultiResolutionImage getEye() {
            if (eye == null) {
               eye = PluginImageUtil.Images.getMultiResolutionImage("icons/login/eye");
            }

            return eye;
         }

         public static BaseMultiResolutionImage getLogo() {
            if (logo == null) {
               logo = PluginImageUtil.Images.getMultiResolutionImage("icons/login/logo");
            }

            return logo;
         }
      }

      private static class NorthPanel {
         private static final String PATH = "/icons/north_panel";
         private static PluginMultiResolutionImage task = null;
         private static PluginMultiResolutionImage statusInProgress = null;
         private static PluginMultiResolutionImage validate = null;
         private static PluginMultiResolutionImage correct = null;
         private static PluginMultiResolutionImage help = null;
         private static PluginMultiResolutionImage run = null;
         private static PluginMultiResolutionImage debug = null;
         private static PluginMultiResolutionImage analyze = null;
         private static PluginMultiResolutionImage publish = null;
         private static PluginMultiResolutionImage changeTask = null;
         private static PluginMultiResolutionImage toggleButton = null;
         private static PluginMultiResolutionImage toggleButtonBg = null;
         private static BaseMultiResolutionImage moon = null;
         private static BaseMultiResolutionImage sun = null;
         private static BaseMultiResolutionImage logo = null;

         public static PluginMultiResolutionImage getTask() {
            if (task == null) {
               BaseMultiResolutionImage taskLight = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/task/light");
               BaseMultiResolutionImage taskDark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/task/dark");
               task = new PluginMultiResolutionImage(2, taskLight, taskDark);
            }

            return task;
         }

         public static PluginMultiResolutionImage getStatusInProgress() {
            if (statusInProgress == null) {
               BaseMultiResolutionImage statusLight = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/status/light");
               BaseMultiResolutionImage statusDark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/status/dark");
               statusInProgress = new PluginMultiResolutionImage(2, statusLight, statusDark);
            }

            return statusInProgress;
         }

         public static PluginMultiResolutionImage getStatus(TaskStatus status) {
            switch ((TaskStatus)ServerEnum.orDefault(status, TaskStatus.UNKNOWN)) {
               case IN_PROGRESS:
                  return getStatusInProgress();
               default:
                  return getStatusInProgress();
            }
         }

         public static PluginMultiResolutionImage getValidate() {
            if (validate == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/validate/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/validate/dark");
               validate = new PluginMultiResolutionImage(2, light, dark);
            }

            return validate;
         }

         public static PluginMultiResolutionImage getCorrect() {
            if (correct == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/correct/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/correct/dark");
               correct = new PluginMultiResolutionImage(2, light, dark);
            }

            return correct;
         }

         public static PluginMultiResolutionImage getHelp() {
            if (help == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/help/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/help/dark");
               help = new PluginMultiResolutionImage(2, light, dark);
            }

            return help;
         }

         public static PluginMultiResolutionImage getRun() {
            if (run == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/run/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/run/dark");
               run = new PluginMultiResolutionImage(2, light, dark);
            }

            return run;
         }

         public static PluginMultiResolutionImage getDebug() {
            if (debug == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/debug/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/debug/dark");
               debug = new PluginMultiResolutionImage(2, light, dark);
            }

            return debug;
         }

         public static PluginMultiResolutionImage getAnalyze() {
            if (analyze == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/analyze/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/analyze/dark");
               analyze = new PluginMultiResolutionImage(2, light, dark);
            }

            return analyze;
         }

         public static PluginMultiResolutionImage getPublish() {
            if (publish == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/publish_game/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/publish_game/dark");
               publish = new PluginMultiResolutionImage(2, light, dark);
            }

            return publish;
         }

         public static PluginMultiResolutionImage getChangeTask() {
            if (changeTask == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/change_task/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/button/change_task/dark");
               changeTask = new PluginMultiResolutionImage(2, light, dark);
            }

            return changeTask;
         }

         public static PluginMultiResolutionImage getToggleButton() {
            if (toggleButton == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/toggle/button/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/toggle/button/dark");
               toggleButton = new PluginMultiResolutionImage(2, light, dark);
            }

            return toggleButton;
         }

         public static PluginMultiResolutionImage getToggleButtonBg() {
            if (toggleButtonBg == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/toggle/bg/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/toggle/bg/dark");
               toggleButtonBg = new PluginMultiResolutionImage(2, light, dark);
            }

            return toggleButtonBg;
         }

         public static BaseMultiResolutionImage getMoon() {
            if (moon == null) {
               moon = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/toggle/moon");
            }

            return moon;
         }

         public static BaseMultiResolutionImage getSun() {
            if (sun == null) {
               sun = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/toggle/sun");
            }

            return sun;
         }

         public static BaseMultiResolutionImage getLogo() {
            if (logo == null) {
               logo = PluginImageUtil.Images.getMultiResolutionImage("/icons/north_panel/logo");
            }

            return logo;
         }
      }

      private static class Settings {
         private static final String PATH = "icons/settings";
         private static BaseMultiResolutionImage toggleButton = null;
         private static BaseMultiResolutionImage trueBg = null;
         private static PluginMultiResolutionImage falseBg = null;
         private static PluginMultiResolutionImage dropdownBg = null;
         private static PluginMultiResolutionImage dropdownArrow = null;
         private static BaseMultiResolutionImage score = null;
         private static PluginMultiResolutionImage noSubscription = null;
         private static BaseMultiResolutionImage premium = null;
         private static BaseMultiResolutionImage premiumPro = null;
         private static BaseMultiResolutionImage premiumMentor = null;
         private static BaseMultiResolutionImage mentorPro = null;
         private static PluginMultiResolutionImage universityBase = null;
         private static BaseMultiResolutionImage universityStandard = null;
         private static BaseMultiResolutionImage universitPro = null;
         private static BaseMultiResolutionImage darkMatter = null;
         private static BaseMultiResolutionImage unread = null;
         private static BaseMultiResolutionImage options = null;

         public static BaseMultiResolutionImage getToggleButton() {
            if (toggleButton == null) {
               toggleButton = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/advanced/toggle/button");
            }

            return toggleButton;
         }

         public static BaseMultiResolutionImage getTrueBg() {
            if (trueBg == null) {
               trueBg = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/advanced/toggle/bg/true");
            }

            return trueBg;
         }

         public static BaseMultiResolutionImage getFalseBg() {
            if (falseBg == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/advanced/toggle/bg/false/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/advanced/toggle/bg/false/dark");
               falseBg = new PluginMultiResolutionImage(2, light, dark);
            }

            return falseBg;
         }

         public static BaseMultiResolutionImage getDropdownBg() {
            if (dropdownBg == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/advanced/dropdown/bg/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/advanced/dropdown/bg/dark");
               dropdownBg = new PluginMultiResolutionImage(2, light, dark);
            }

            return dropdownBg;
         }

         public static BaseMultiResolutionImage getDropdownArrow() {
            if (dropdownArrow == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/advanced/dropdown/arrow/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/advanced/dropdown/arrow/dark");
               dropdownArrow = new PluginMultiResolutionImage(2, light, dark);
            }

            return dropdownArrow;
         }

         public static BaseMultiResolutionImage getScore() {
            if (score == null) {
               score = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/score");
            }

            return score;
         }

         public static BaseMultiResolutionImage getNoSubscription() {
            if (noSubscription == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/no_subscription/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/no_subscription/dark");
               noSubscription = new PluginMultiResolutionImage(2, light, dark);
            }

            return noSubscription;
         }

         public static BaseMultiResolutionImage getPremium() {
            if (premium == null) {
               premium = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/premium");
            }

            return premium;
         }

         public static BaseMultiResolutionImage getPremiumPro() {
            if (premiumPro == null) {
               premiumPro = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/premium_pro");
            }

            return premiumPro;
         }

         public static BaseMultiResolutionImage getPremiumMentor() {
            if (premiumMentor == null) {
               premiumMentor = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/premium_mentor");
            }

            return premiumMentor;
         }

         public static BaseMultiResolutionImage getMentorPro() {
            if (mentorPro == null) {
               mentorPro = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/mentor_pro");
            }

            return mentorPro;
         }

         public static BaseMultiResolutionImage getUniversityBase() {
            if (universityBase == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/university_base/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/university_base/dark");
               universityBase = new PluginMultiResolutionImage(2, light, dark);
            }

            return universityBase;
         }

         public static BaseMultiResolutionImage getUniversityStandard() {
            if (universityStandard == null) {
               universityStandard = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/university_standard");
            }

            return universityStandard;
         }

         public static BaseMultiResolutionImage getUniversityPro() {
            if (universitPro == null) {
               universitPro = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/subscription/university_pro");
            }

            return universitPro;
         }

         public static BaseMultiResolutionImage getDarkMatter() {
            if (darkMatter == null) {
               darkMatter = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/dark_matter");
            }

            return darkMatter;
         }

         public static BaseMultiResolutionImage getUnread() {
            if (unread == null) {
               unread = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/unread");
            }

            return unread;
         }

         public static BaseMultiResolutionImage getOptions() {
            if (options == null) {
               options = PluginImageUtil.Images.getMultiResolutionImage("icons/settings/options");
            }

            return options;
         }
      }

      private static class TaskCard {
         private static final String PATH = "/icons/task_card";
         private static BaseMultiResolutionImage darkMatter = null;
         private static PluginMultiResolutionImage statusOpened = null;
         private static PluginMultiResolutionImage statusInProgress = null;
         private static PluginMultiResolutionImage statusDone = null;
         private static PluginMultiResolutionImage statusLocked = null;
         private static BaseMultiResolutionImage filledStar = null;
         private static BaseMultiResolutionImage halfFilledStar = null;
         private static BaseMultiResolutionImage nonFilledStar = null;
         private static BaseMultiResolutionImage task = null;
         private static BaseMultiResolutionImage complexityEasy = null;
         private static BaseMultiResolutionImage complexityMedium = null;
         private static BaseMultiResolutionImage complexityHard = null;
         private static BaseMultiResolutionImage complexityEpic = null;
         private static BaseMultiResolutionImage amigo = null;
         private static BaseMultiResolutionImage diego = null;
         private static BaseMultiResolutionImage elly = null;
         private static BaseMultiResolutionImage julio = null;
         private static BaseMultiResolutionImage kim = null;
         private static BaseMultiResolutionImage professor = null;
         private static BaseMultiResolutionImage risha = null;
         private static BaseMultiResolutionImage zapp = null;
         private static BaseMultiResolutionImage zoidberg = null;
         private static BaseMultiResolutionImage amigoLocked = null;
         private static BaseMultiResolutionImage diegoLocked = null;
         private static BaseMultiResolutionImage ellyLocked = null;
         private static BaseMultiResolutionImage julioLocked = null;
         private static BaseMultiResolutionImage kimLocked = null;
         private static BaseMultiResolutionImage professorLocked = null;
         private static BaseMultiResolutionImage rishaLocked = null;
         private static BaseMultiResolutionImage zappLocked = null;
         private static BaseMultiResolutionImage zoidbergLocked = null;

         public static BaseMultiResolutionImage getDarkMatter() {
            if (darkMatter == null) {
               darkMatter = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/dark_matter");
            }

            return darkMatter;
         }

         public static BaseMultiResolutionImage getStatus(TaskStatus taskStatus) {
            switch ((TaskStatus)ServerEnum.orDefault(taskStatus, TaskStatus.UNKNOWN)) {
               case ASSIGNED:
                  return getStatusOpened();
               case IN_PROGRESS:
                  return getStatusInProgress();
               case SOLVED:
               case SOLVED_FINAL:
                  return getStatusDone();
               default:
                  return getStatusLocked();
            }
         }

         private static BaseMultiResolutionImage getStatusOpened() {
            if (statusOpened == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/status/opened/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/status/opened/dark");
               statusOpened = new PluginMultiResolutionImage(2, light, dark);
            }

            return statusOpened;
         }

         private static BaseMultiResolutionImage getStatusInProgress() {
            if (statusInProgress == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/status/in_progress/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/status/in_progress/dark");
               statusInProgress = new PluginMultiResolutionImage(2, light, dark);
            }

            return statusInProgress;
         }

         private static BaseMultiResolutionImage getStatusDone() {
            if (statusDone == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/status/done/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/status/done/dark");
               statusDone = new PluginMultiResolutionImage(2, light, dark);
            }

            return statusDone;
         }

         private static BaseMultiResolutionImage getStatusLocked() {
            if (statusLocked == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/status/locked/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/status/locked/dark");
               statusLocked = new PluginMultiResolutionImage(2, light, dark);
            }

            return statusLocked;
         }

         public static BaseMultiResolutionImage getFilledStar() {
            if (filledStar == null) {
               filledStar = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/star/filled");
            }

            return filledStar;
         }

         public static BaseMultiResolutionImage getHalfFilledStar() {
            if (halfFilledStar == null) {
               halfFilledStar = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/star/half_filled");
            }

            return halfFilledStar;
         }

         public static BaseMultiResolutionImage getNonFilledStar() {
            if (nonFilledStar == null) {
               nonFilledStar = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/star/non_filled");
            }

            return nonFilledStar;
         }

         public static BaseMultiResolutionImage getTask() {
            if (task == null) {
               task = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/task");
            }

            return task;
         }

         public static BaseMultiResolutionImage getComplexity(Complexity complexity) {
            switch ((Complexity)ServerEnum.orDefault(complexity, Complexity.UNKNOWN)) {
               case EASY:
                  return getComplexityEasy();
               case MEDIUM:
                  return getComplexityMedium();
               case HARD:
                  return getComplexityHard();
               case FUTURE:
                  return getComplexityEpic();
               default:
                  return getComplexityMedium();
            }
         }

         private static BaseMultiResolutionImage getComplexityEasy() {
            if (complexityEasy == null) {
               complexityEasy = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/complexity/easy");
            }

            return complexityEasy;
         }

         private static BaseMultiResolutionImage getComplexityMedium() {
            if (complexityMedium == null) {
               complexityMedium = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/complexity/medium");
            }

            return complexityMedium;
         }

         private static BaseMultiResolutionImage getComplexityHard() {
            if (complexityHard == null) {
               complexityHard = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/complexity/hard");
            }

            return complexityHard;
         }

         private static BaseMultiResolutionImage getComplexityEpic() {
            if (complexityEpic == null) {
               complexityEpic = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/complexity/epic");
            }

            return complexityEpic;
         }

         public static BaseMultiResolutionImage getTeacher(Teacher teacher, boolean isLocked) {
            switch ((Teacher)ServerEnum.orDefault(teacher, Teacher.UNKNOWN)) {
               case ZAPP:
                  return isLocked ? getZappLocked() : getZapp();
               case AMIGO:
                  return isLocked ? getAmigoLocked() : getAmigo();
               case BENDER:
                  return isLocked ? getDiegoLocked() : getDiego();
               case HERMES:
                  return isLocked ? getRishaLocked() : getRisha();
               case LEELA:
                  return isLocked ? getEllyLocked() : getElly();
               case ZOIDBERG:
                  return isLocked ? getZoidbergLocked() : getZoidberg();
               case FRY:
                  return isLocked ? getJulioLocked() : getJulio();
               case EMY:
                  return isLocked ? getKimLocked() : getKim();
               case PROFESSOR:
                  return isLocked ? getProfessorLocked() : getProfessor();
               default:
                  BaseMultiResolutionImage downloaded = TeacherImages.cardImage(ServerEnum.orDefault(teacher, Teacher.UNKNOWN), isLocked);
                  if (downloaded != null) {
                     return downloaded;
                  } else {
                     TeacherImages.request(ServerEnum.orDefault(teacher, Teacher.UNKNOWN));
                     return isLocked ? getAmigoLocked() : getAmigo();
                  }
            }
         }

         private static BaseMultiResolutionImage getAmigo() {
            if (amigo == null) {
               amigo = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/amigo");
            }

            return amigo;
         }

         private static BaseMultiResolutionImage getDiego() {
            if (diego == null) {
               diego = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/diego");
            }

            return diego;
         }

         private static BaseMultiResolutionImage getElly() {
            if (elly == null) {
               elly = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/elly");
            }

            return elly;
         }

         private static BaseMultiResolutionImage getJulio() {
            if (julio == null) {
               julio = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/julio");
            }

            return julio;
         }

         private static BaseMultiResolutionImage getKim() {
            if (kim == null) {
               kim = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/kim");
            }

            return kim;
         }

         private static BaseMultiResolutionImage getProfessor() {
            if (professor == null) {
               professor = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/professor");
            }

            return professor;
         }

         private static BaseMultiResolutionImage getRisha() {
            if (risha == null) {
               risha = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/risha");
            }

            return risha;
         }

         private static BaseMultiResolutionImage getZapp() {
            if (zapp == null) {
               zapp = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/zapp");
            }

            return zapp;
         }

         private static BaseMultiResolutionImage getZoidberg() {
            if (zoidberg == null) {
               zoidberg = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/zoidberg");
            }

            return zoidberg;
         }

         private static BaseMultiResolutionImage getAmigoLocked() {
            if (amigoLocked == null) {
               amigoLocked = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/locked/amigo");
            }

            return amigoLocked;
         }

         private static BaseMultiResolutionImage getDiegoLocked() {
            if (diegoLocked == null) {
               diegoLocked = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/locked/diego");
            }

            return diegoLocked;
         }

         private static BaseMultiResolutionImage getEllyLocked() {
            if (ellyLocked == null) {
               ellyLocked = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/locked/elly");
            }

            return ellyLocked;
         }

         private static BaseMultiResolutionImage getJulioLocked() {
            if (julioLocked == null) {
               julioLocked = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/locked/julio");
            }

            return julioLocked;
         }

         private static BaseMultiResolutionImage getKimLocked() {
            if (kimLocked == null) {
               kimLocked = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/locked/kim");
            }

            return kimLocked;
         }

         private static BaseMultiResolutionImage getProfessorLocked() {
            if (professorLocked == null) {
               professorLocked = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/locked/professor");
            }

            return professorLocked;
         }

         private static BaseMultiResolutionImage getRishaLocked() {
            if (rishaLocked == null) {
               rishaLocked = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/locked/risha");
            }

            return rishaLocked;
         }

         private static BaseMultiResolutionImage getZappLocked() {
            if (zappLocked == null) {
               zappLocked = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/locked/zapp");
            }

            return zappLocked;
         }

         private static BaseMultiResolutionImage getZoidbergLocked() {
            if (zoidbergLocked == null) {
               zoidbergLocked = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_card/teacher/locked/zoidberg");
            }

            return zoidbergLocked;
         }
      }

      private static class TaskPreview {
         private static final String PATH = "/icons/task_preview";
         private static BaseMultiResolutionImage darkMatter = null;
         private static BaseMultiResolutionImage averageAttempts = null;
         private static PluginMultiResolutionImage statusOpened = null;
         private static PluginMultiResolutionImage statusInProgress = null;
         private static PluginMultiResolutionImage statusDone = null;
         private static PluginMultiResolutionImage statusLocked = null;
         private static BaseMultiResolutionImage task = null;
         private static BaseMultiResolutionImage amigo = null;
         private static BaseMultiResolutionImage diego = null;
         private static BaseMultiResolutionImage elly = null;
         private static BaseMultiResolutionImage julio = null;
         private static BaseMultiResolutionImage kim = null;
         private static BaseMultiResolutionImage professor = null;
         private static BaseMultiResolutionImage risha = null;
         private static BaseMultiResolutionImage zapp = null;
         private static BaseMultiResolutionImage zoidberg = null;

         public static BaseMultiResolutionImage getDarkMatter() {
            if (darkMatter == null) {
               darkMatter = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/dark_matter");
            }

            return darkMatter;
         }

         public static BaseMultiResolutionImage getAverageAttempts() {
            if (averageAttempts == null) {
               averageAttempts = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/average_attempts");
            }

            return averageAttempts;
         }

         public static BaseMultiResolutionImage getStatus(TaskStatus taskStatus) {
            switch ((TaskStatus)ServerEnum.orDefault(taskStatus, TaskStatus.UNKNOWN)) {
               case ASSIGNED:
                  return getStatusOpened();
               case IN_PROGRESS:
                  return getStatusInProgress();
               case SOLVED:
               case SOLVED_FINAL:
                  return getStatusDone();
               default:
                  return getStatusLocked();
            }
         }

         private static BaseMultiResolutionImage getStatusOpened() {
            if (statusOpened == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/status/opened/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/status/opened/dark");
               statusOpened = new PluginMultiResolutionImage(2, light, dark);
            }

            return statusOpened;
         }

         private static BaseMultiResolutionImage getStatusInProgress() {
            if (statusInProgress == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/status/in_progress/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/status/in_progress/dark");
               statusInProgress = new PluginMultiResolutionImage(2, light, dark);
            }

            return statusInProgress;
         }

         private static BaseMultiResolutionImage getStatusDone() {
            if (statusDone == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/status/done/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/status/done/dark");
               statusDone = new PluginMultiResolutionImage(2, light, dark);
            }

            return statusDone;
         }

         private static BaseMultiResolutionImage getStatusLocked() {
            if (statusLocked == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/status/locked/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/status/locked/dark");
               statusLocked = new PluginMultiResolutionImage(2, light, dark);
            }

            return statusLocked;
         }

         public static BaseMultiResolutionImage getTask() {
            if (task == null) {
               task = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/task");
            }

            return task;
         }

         public static BaseMultiResolutionImage getTeacher(Teacher teacher) {
            switch ((Teacher)ServerEnum.orDefault(teacher, Teacher.UNKNOWN)) {
               case ZAPP:
                  return getZapp();
               case AMIGO:
                  return getAmigo();
               case BENDER:
                  return getDiego();
               case HERMES:
                  return getRisha();
               case LEELA:
                  return getElly();
               case ZOIDBERG:
                  return getZoidberg();
               case FRY:
                  return getJulio();
               case EMY:
                  return getKim();
               case PROFESSOR:
                  return getProfessor();
               default:
                  BaseMultiResolutionImage downloaded = TeacherImages.previewImage(ServerEnum.orDefault(teacher, Teacher.UNKNOWN));
                  if (downloaded != null) {
                     return downloaded;
                  } else {
                     TeacherImages.request(ServerEnum.orDefault(teacher, Teacher.UNKNOWN));
                     return getAmigo();
                  }
            }
         }

         private static BaseMultiResolutionImage getAmigo() {
            if (amigo == null) {
               amigo = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/teacher/amigo");
            }

            return amigo;
         }

         private static BaseMultiResolutionImage getDiego() {
            if (diego == null) {
               diego = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/teacher/diego");
            }

            return diego;
         }

         private static BaseMultiResolutionImage getElly() {
            if (elly == null) {
               elly = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/teacher/elly");
            }

            return elly;
         }

         private static BaseMultiResolutionImage getJulio() {
            if (julio == null) {
               julio = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/teacher/julio");
            }

            return julio;
         }

         private static BaseMultiResolutionImage getKim() {
            if (kim == null) {
               kim = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/teacher/kim");
            }

            return kim;
         }

         private static BaseMultiResolutionImage getProfessor() {
            if (professor == null) {
               professor = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/teacher/professor");
            }

            return professor;
         }

         private static BaseMultiResolutionImage getRisha() {
            if (risha == null) {
               risha = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/teacher/risha");
            }

            return risha;
         }

         private static BaseMultiResolutionImage getZapp() {
            if (zapp == null) {
               zapp = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/teacher/zapp");
            }

            return zapp;
         }

         private static BaseMultiResolutionImage getZoidberg() {
            if (zoidberg == null) {
               zoidberg = PluginImageUtil.Images.getMultiResolutionImage("/icons/task_preview/teacher/zoidberg");
            }

            return zoidberg;
         }
      }

      private static class TaskSolved {
         private static final String PATH = "icons/task_solved";
         private static BaseMultiResolutionImage attempts = null;
         private static BaseMultiResolutionImage averageNumber = null;
         private static BaseMultiResolutionImage betterThan = null;
         private static BaseMultiResolutionImage darkMatter = null;
         private static PluginMultiResolutionImage close = null;
         private static PluginMultiResolutionImage professor = null;

         public static BaseMultiResolutionImage getAttempts() {
            if (attempts == null) {
               attempts = PluginImageUtil.Images.getMultiResolutionImage("icons/task_solved/attempts");
            }

            return attempts;
         }

         public static BaseMultiResolutionImage getAverageNumber() {
            if (averageNumber == null) {
               averageNumber = PluginImageUtil.Images.getMultiResolutionImage("icons/task_solved/average_number");
            }

            return averageNumber;
         }

         public static BaseMultiResolutionImage getBetterThan() {
            if (betterThan == null) {
               betterThan = PluginImageUtil.Images.getMultiResolutionImage("icons/task_solved/better_than");
            }

            return betterThan;
         }

         public static BaseMultiResolutionImage getDarkMatter() {
            if (darkMatter == null) {
               darkMatter = PluginImageUtil.Images.getMultiResolutionImage("icons/task_solved/dark_matter");
            }

            return darkMatter;
         }

         public static BaseMultiResolutionImage getClose() {
            if (close == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("icons/task_solved/close/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("icons/task_solved/close/dark");
               close = new PluginMultiResolutionImage(2, light, dark);
            }

            return close;
         }

         public static BaseMultiResolutionImage getProfessor() {
            if (professor == null) {
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("icons/task_solved/professor/light");
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("icons/task_solved/professor/dark");
               professor = new PluginMultiResolutionImage(2, light, dark);
            }

            return professor;
         }
      }

      private static class TreeView {
         private static final String PATH = "/icons/tree_view";
         private static PluginMultiResolutionImage expanded = null;
         private static PluginMultiResolutionImage collapsed = null;
         private static PluginMultiResolutionImage directory = null;

         public static PluginMultiResolutionImage getExpanded() {
            if (expanded == null) {
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/tree_view/expanded/dark");
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/tree_view/expanded/light");
               expanded = new PluginMultiResolutionImage(2, light, dark);
            }

            return expanded;
         }

         public static PluginMultiResolutionImage getCollapsed() {
            if (collapsed == null) {
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/tree_view/collapsed/dark");
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/tree_view/collapsed/light");
               collapsed = new PluginMultiResolutionImage(2, light, dark);
            }

            return collapsed;
         }

         public static PluginMultiResolutionImage getDirectory() {
            if (directory == null) {
               BaseMultiResolutionImage dark = PluginImageUtil.Images.getMultiResolutionImage("/icons/tree_view/directory/dark");
               BaseMultiResolutionImage light = PluginImageUtil.Images.getMultiResolutionImage("/icons/tree_view/directory/light");
               directory = new PluginMultiResolutionImage(2, light, dark);
            }

            return directory;
         }
      }

      private static class Validation {
         private static final String PATH = "icons/validation";
         private static BaseMultiResolutionImage failed = null;
         private static BaseMultiResolutionImage requirementFailed = null;
         private static BaseMultiResolutionImage success = null;
         private static BaseMultiResolutionImage requirementSuccess = null;

         public static BaseMultiResolutionImage getFailed() {
            if (failed == null) {
               failed = PluginImageUtil.Images.getMultiResolutionImage("icons/validation/failed");
            }

            return failed;
         }

         public static BaseMultiResolutionImage getRequirementFailed() {
            if (requirementFailed == null) {
               requirementFailed = PluginImageUtil.Images.getMultiResolutionImage("icons/validation/failed/requirement");
            }

            return requirementFailed;
         }

         public static BaseMultiResolutionImage getSuccess() {
            if (success == null) {
               success = PluginImageUtil.Images.getMultiResolutionImage("icons/validation/success");
            }

            return success;
         }

         public static BaseMultiResolutionImage getRequirementSuccess() {
            if (requirementSuccess == null) {
               requirementSuccess = PluginImageUtil.Images.getMultiResolutionImage("icons/validation/success/requirement");
            }

            return requirementSuccess;
         }
      }
   }
}
