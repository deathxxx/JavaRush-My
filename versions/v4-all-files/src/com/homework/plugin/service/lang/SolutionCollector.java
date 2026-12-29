package com.homework.plugin.service.lang;

import com.homework.plugin.client.dto.TaskFileInfo;
import com.homework.plugin.client.dto.v2.TaskRunBodyV2;
import com.homework.plugin.ui.RunTexts;
import com.intellij.openapi.util.io.FileTooBigException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.commons.codec.binary.Base64;

public final class SolutionCollector {
   static boolean vanishedMidWalk(Path root, Path file, IOException failure) {
      return file != null
         && !file.equals(root)
         && (failure instanceof NoSuchFileException || failure instanceof NotDirectoryException)
         && !Files.exists(file, LinkOption.NOFOLLOW_LINKS);
   }

   private SolutionCollector() {
   }

   public static TaskFileInfo[] collectV1(
      final Path taskFilesRootPath,
      String normalizedKey,
      String taskKey,
      final String questTitle,
      final SolutionCollector.Source source,
      Consumer<List<String>> sizeLimited,
      Consumer<List<SentFile>> sent
   ) {
      final Path sourceFilesPath = source.sourceFilesPath();
      final List<TaskFileInfo> taskFileInfos = new ArrayList<>();
      final List<SentFile> sentFiles = new ArrayList<>();
      final int[] filtered = new int[]{0};
      final int[] binary = new int[]{0};
      final int[] vanished = new int[]{0};
      final SolutionFileFilter.Profile profile = SolutionFileFilter.profileFor(normalizedKey);
      final List<String> skippedFolders = new ArrayList<>();
      final List<String> skippedLarge = new ArrayList<>();
      final List<String> namedLarge = new ArrayList<>();
      final List<String> sentPaths = new ArrayList<>();
      final String sessionLogDirectory = SolutionFileFilter.knowsSessionLog(profile) ? source.sessionLogDirectory().get() : null;

      try {
         Files.walkFileTree(
            taskFilesRootPath,
            new SimpleFileVisitor<Path>() {
               public FileVisitResult visitFileFailed(Path file, IOException failure) throws IOException {
                  if (SolutionCollector.vanishedMidWalk(taskFilesRootPath, file, failure)) {
                     vanished[0]++;
                     return FileVisitResult.CONTINUE;
                  } else {
                     throw new SolutionFilesUnreadable(SolutionFilesReport.relativePath(taskFilesRootPath.toString(), file.toString()), failure);
                  }
               }

               public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                  Path name = dir.getFileName();
                  if (!dir.equals(taskFilesRootPath) && name != null && SolutionFileFilter.skipsDirectory(profile, taskFilesRootPath, dir)) {
                     skippedFolders.add(SolutionFilesReport.relativePath(taskFilesRootPath.toString(), dir.toString()));
                     return FileVisitResult.SKIP_SUBTREE;
                  } else {
                     return FileVisitResult.CONTINUE;
                  }
               }

               public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                  if (!Files.isDirectory(file)) {
                     if (!SolutionFileFilter.isSendable(profile, taskFilesRootPath, file)
                        || !SolutionFileFilter.sessionLogAllows(profile, taskFilesRootPath, file, sessionLogDirectory)
                        || SendRuleV2.isWriteTemporary(file.getFileName().toString())) {
                        filtered[0]++;
                        return FileVisitResult.CONTINUE;
                     }

                     long size;
                     try {
                        size = attrs.isSymbolicLink() ? Files.size(file) : attrs.size();
                     } catch (IOException e) {
                        vanished[0]++;
                        return FileVisitResult.CONTINUE;
                     }

                     if (!SolutionFileFilter.fitsSize(profile, taskFilesRootPath, file, size, sessionLogDirectory)) {
                        String relative = SolutionFilesReport.relativePath(taskFilesRootPath.toString(), file.toString());
                        skippedLarge.add(relative);
                        if (!SolutionCollector.isBinaryFile(file) && !SolutionFileFilter.binaryBySet(profile, file)) {
                           namedLarge.add(relative);
                        }

                        return FileVisitResult.CONTINUE;
                     }

                     if (SolutionCollector.isBinaryFile(file) || SolutionFileFilter.binaryBySet(profile, file)) {
                        binary[0]++;
                        return FileVisitResult.CONTINUE;
                     }

                     String subPath = SolutionCollector.subPathV1(file.toString(), sourceFilesPath.toString(), System.getProperty("file.separator"), questTitle);
                     TaskFileInfo taskFileInfo = new TaskFileInfo();
                     taskFileInfo.path = subPath;
                     Base64 base64 = new Base64();

                     byte[] content;
                     try {
                        content = SentSolutionFiles.contentToSend(profile, file, source.vfs());
                     } catch (IOException e) {
                        if (!Files.exists(file)) {
                           vanished[0]++;
                           return FileVisitResult.CONTINUE;
                        }

                        throw new SolutionFilesUnreadable(SolutionFilesReport.relativePath(taskFilesRootPath.toString(), file.toString()), e);
                     }

                     if (content == null) {
                        if (!Files.exists(file)) {
                           vanished[0]++;
                           return FileVisitResult.CONTINUE;
                        }

                        throw new SolutionFilesUnreadable(SolutionFilesReport.relativePath(taskFilesRootPath.toString(), file.toString()), null);
                     }

                     taskFileInfo.content = new String(base64.encode(content));
                     taskFileInfos.add(taskFileInfo);
                     String relative = SolutionFilesReport.relativePath(taskFilesRootPath.toString(), file.toString());
                     sentPaths.add(relative);
                     sentFiles.add(SentFile.of(relative, SentSolutionFiles.signedBytes(profile, file, content, null)));
                  }

                  return FileVisitResult.CONTINUE;
               }
            }
         );
      } catch (IOException e) {
         throw new SolutionFilesUnreadable(SolutionFilesReport.relativePath(taskFilesRootPath.toString(), taskFilesRootPath.toString()), e);
      }

      String report = SolutionFilesReport.summary(taskKey, taskFileInfos.size(), filtered[0], binary[0], vanished[0], skippedFolders, skippedLarge);
      if (report != null) {
         source.log().log(Level.INFO, report);
      }

      sizeLimited.accept(List.copyOf(namedLarge));
      sent.accept(List.copyOf(sentFiles));
      return SentSolutionFiles.inSendingOrder(profile, taskFileInfos, sentPaths, sessionLogDirectory).toArray(new TaskFileInfo[0]);
   }

   public static TaskFileInfo[] collectV1(
      Path taskFilesRootPath, String normalizedKey, String taskKey, String questTitle, SolutionCollector.Source source, Consumer<List<String>> sizeLimited
   ) {
      return collectV1(taskFilesRootPath, normalizedKey, taskKey, questTitle, source, sizeLimited, sentFiles -> {});
   }

   public static TaskFileInfo[] collectV1(Path taskFilesRootPath, String normalizedKey, String taskKey, String questTitle, SolutionCollector.Source source) {
      return collectV1(taskFilesRootPath, normalizedKey, taskKey, questTitle, source, skippedBySizeLimit -> {});
   }

   public static SolutionCollector.CollectedV2 collectV2(
      final Path taskFilesRootPath, String normalizedKey, String taskKey, final String questTitle, final SolutionCollector.Source source
   ) {
      final Path sourceFilesPath = source.sourceFilesPath();
      final SolutionFileFilter.Profile profile = SolutionFileFilter.profileFor(normalizedKey);
      final SubmitSet set = SolutionFileFilter.setOf(profile);
      final String sessionLogDirectory = SolutionFileFilter.knowsSessionLog(profile) ? source.sessionLogDirectory().get() : null;
      final List<SolutionCollector.Sent> sent = new ArrayList<>();
      final List<String> skippedFolders = new ArrayList<>();
      final List<String> sizeLimited = new ArrayList<>();
      final List<String> tooBig = new ArrayList<>();
      final List<String> badNames = new ArrayList<>();
      final List<String> overBudget = new ArrayList<>();
      final long[] binaryTotal = new long[]{0L};
      final boolean[] fullForm = new boolean[]{false};
      final int[] filtered = new int[]{0};
      final int[] vanished = new int[]{0};

      try {
         Files.walkFileTree(
            taskFilesRootPath,
            new SimpleFileVisitor<Path>() {
               public FileVisitResult visitFileFailed(Path file, IOException failure) throws IOException {
                  if (SolutionCollector.vanishedMidWalk(taskFilesRootPath, file, failure)) {
                     vanished[0]++;
                     return FileVisitResult.CONTINUE;
                  } else {
                     throw new SolutionFilesUnreadable(SolutionFilesReport.relativePath(taskFilesRootPath.toString(), file.toString()), failure);
                  }
               }

               public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                  Path name = dir.getFileName();
                  if (!dir.equals(taskFilesRootPath) && name != null && SolutionFileFilter.skipsDirectory(profile, taskFilesRootPath, dir)) {
                     skippedFolders.add(SolutionFilesReport.relativePath(taskFilesRootPath.toString(), dir.toString()));
                     return FileVisitResult.SKIP_SUBTREE;
                  } else {
                     return FileVisitResult.CONTINUE;
                  }
               }

               public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                  if (Files.isDirectory(file)) {
                     return FileVisitResult.CONTINUE;
                  }

                  String[] lowered = SolutionFileFilter.lowered(taskFilesRootPath, file);
                  String relative = SolutionFilesReport.relativePath(taskFilesRootPath.toString(), file.toString());
                  if (lowered != null
                     && !set.inClosedFolder(lowered)
                     && !SendRuleV2.closedList(lowered, set)
                     && SolutionFileFilter.sessionLogAllows(profile, taskFilesRootPath, file, sessionLogDirectory)) {
                     List<String> segments = new ArrayList<>();
                     taskFilesRootPath.relativize(file).forEach(segment -> segments.add(segment.toString()));
                     if (SendRuleV2.badName(segments)) {
                        badNames.add(relative);
                        return FileVisitResult.CONTINUE;
                     }

                     if (LayoutMemory.isLink(taskFilesRootPath, file)) {
                        return FileVisitResult.CONTINUE;
                     }

                     long size;
                     try {
                        size = attrs.isSymbolicLink() ? Files.size(file) : attrs.size();
                     } catch (IOException e) {
                        vanished[0]++;
                        return FileVisitResult.CONTINUE;
                     }

                     byte[] bytes = null;

                     SendRuleV2.Kind kind;
                     try {
                        if (size > 1048576L) {
                           try (InputStream in = Files.newInputStream(file)) {
                              kind = SendRuleV2.kind(in.readNBytes(8192), false);
                           }
                        } else {
                           bytes = SentSolutionFiles.readRegularFile(file, 1048576L);
                           kind = SendRuleV2.kind(bytes, true);
                        }
                     } catch (FileTooBigException grew) {
                        tooBig.add(relative);
                        return FileVisitResult.CONTINUE;
                     } catch (IOException e) {
                        if (!Files.exists(file)) {
                           vanished[0]++;
                           return FileVisitResult.CONTINUE;
                        }

                        throw new SolutionFilesUnreadable(relative, e);
                     }

                     long modified = attrs.lastModifiedTime().toMillis();
                     String v1Form = SolutionCollector.subPathV1(file.toString(), sourceFilesPath.toString(), System.getProperty("file.separator"), questTitle);
                     String path = SolutionCollector.pathV2(v1Form, sourceFilesPath, file, relative);
                     String full = sourceFilesPath.relativize(file).toString().replace('\\', '/');
                     if (!path.equals(v1Form)) {
                        fullForm[0] = true;
                     }

                     if (kind == SendRuleV2.Kind.BINARY) {
                        if (bytes == null) {
                           tooBig.add(relative);
                           return FileVisitResult.CONTINUE;
                        } else if (binaryTotal[0] + bytes.length > 6291456L) {
                           overBudget.add(relative);
                           return FileVisitResult.CONTINUE;
                        } else {
                           binaryTotal[0] = binaryTotal[0] + bytes.length;
                           sent.add(
                              new SolutionCollector.Sent(
                                 new TaskRunBodyV2.File(path, java.util.Base64.getEncoder().encodeToString(bytes)),
                                 relative,
                                 modified,
                                 true,
                                 full,
                                 SentFile.of(relative, bytes)
                              )
                           );
                           return FileVisitResult.CONTINUE;
                        }
                     } else {
                        if (!set.sendable(lowered)) {
                           filtered[0]++;
                           return FileVisitResult.CONTINUE;
                        }

                        if (bytes != null && SendRuleV2.textPicture(file.getFileName().toString(), bytes)) {
                           source.log().log(Level.INFO, "Not sent (file protocol v2): " + relative + " is a picture written as base64 text");
                           filtered[0]++;
                           return FileVisitResult.CONTINUE;
                        }

                        if (!SolutionFileFilter.fitsSize(profile, taskFilesRootPath, file, size, sessionLogDirectory)) {
                           sizeLimited.add(relative);
                           return FileVisitResult.CONTINUE;
                        }

                        byte[] content;
                        try {
                           content = SentSolutionFiles.contentToSend(profile, file, source.vfs());
                        } catch (IOException e) {
                           if (!Files.exists(file)) {
                              vanished[0]++;
                              return FileVisitResult.CONTINUE;
                           }

                           throw new SolutionFilesUnreadable(relative, e);
                        }

                        if (content == null) {
                           if (!Files.exists(file)) {
                              vanished[0]++;
                              return FileVisitResult.CONTINUE;
                           } else {
                              throw new SolutionFilesUnreadable(relative, null);
                           }
                        } else if (bytes == null && SendRuleV2.textPicture(file.getFileName().toString(), content)) {
                           source.log().log(Level.INFO, "Not sent (file protocol v2): " + relative + " is a picture written as base64 text");
                           filtered[0]++;
                           return FileVisitResult.CONTINUE;
                        } else {
                           sent.add(
                              new SolutionCollector.Sent(
                                 new TaskRunBodyV2.File(path, java.util.Base64.getEncoder().encodeToString(content)),
                                 relative,
                                 modified,
                                 false,
                                 full,
                                 SentFile.of(relative, SentSolutionFiles.signedBytes(profile, file, content, bytes))
                              )
                           );
                           return FileVisitResult.CONTINUE;
                        }
                     }
                  } else {
                     filtered[0]++;
                     return FileVisitResult.CONTINUE;
                  }
               }
            }
         );
      } catch (IOException e) {
         throw new SolutionFilesUnreadable(SolutionFilesReport.relativePath(taskFilesRootPath.toString(), taskFilesRootPath.toString()), e);
      }

      List<String> casePairs = new ArrayList<>();
      List<SolutionCollector.Sent> kept = keepNewestOfPairs(sent, casePairs);
      String report = SolutionFilesReport.summary(taskKey, kept.size(), filtered[0], 0, vanished[0], skippedFolders, sizeLimited);
      if (report != null) {
         source.log().log(Level.INFO, report);
      }

      if (!tooBig.isEmpty() || !badNames.isEmpty() || !casePairs.isEmpty() || !overBudget.isEmpty()) {
         source.log()
            .log(
               Level.INFO,
               "Not sent (file protocol v2) for "
                  + taskKey
                  + ": over 1 MB "
                  + tooBig
                  + ", names against ПФ-7 "
                  + badNames
                  + ", case pairs "
                  + casePairs
                  + ", over the body budget "
                  + overBudget
            );
      }

      List<TaskRunBodyV2.File> files = new ArrayList<>();
      List<String> relatives = new ArrayList<>();

      for (SolutionCollector.Sent one : kept) {
         files.add(fullForm[0] ? new TaskRunBodyV2.File(one.full(), one.file().content) : one.file());
         relatives.add(one.relative());
      }

      List<RunTexts.Sent> largest = RunTexts.largest(
         kept.stream()
            .filter(one -> one.binary() && !LayoutMemory.isResource(taskFilesRootPath, taskFilesRootPath.resolve(one.relative())))
            .map(one -> fullForm[0] ? new TaskRunBodyV2.File(one.full(), one.file().content) : one.file())
            .toList()
      );
      List<SentFile> signed = kept.stream().map(SolutionCollector.Sent::signed).filter(Objects::nonNull).toList();
      return new SolutionCollector.CollectedV2(
         List.copyOf(SentSolutionFiles.inSendingOrder(profile, files, relatives, sessionLogDirectory)),
         List.copyOf(sizeLimited),
         List.copyOf(tooBig),
         List.copyOf(badNames),
         List.copyOf(casePairs),
         List.copyOf(overBudget),
         largest,
         signed
      );
   }

   static String pathV2(String v1Form, Path sourceFilesPath, Path file, String relative) {
      String inTask = relative.replace('\\', '/');
      return !v1Form.equals(inTask) && !v1Form.endsWith("/" + inTask) ? sourceFilesPath.relativize(file).toString().replace('\\', '/') : v1Form;
   }

   static List<SolutionCollector.Sent> keepNewestOfPairs(List<SolutionCollector.Sent> sent, List<String> dropped) {
      Map<String, SolutionCollector.Sent> newest = new HashMap<>();

      for (SolutionCollector.Sent one : sent) {
         newest.merge(SendRuleV2.pairKey(one.relative()), one, (a, b) -> (SolutionCollector.Sent)(b.modified() > a.modified() ? b : a));
      }

      List<SolutionCollector.Sent> kept = new ArrayList<>();

      for (SolutionCollector.Sent one : sent) {
         if (newest.get(SendRuleV2.pairKey(one.relative())) == one) {
            kept.add(one);
         } else {
            dropped.add(one.relative());
         }
      }

      return kept;
   }

   static String subPathV1(String file, String sourceRoot, String separator, String questTitle) {
      String subPath = file.replace(sourceRoot + separator, "").replace("\\", "/");
      if (subPath.contains("csharp/")) {
         subPath = subPath.split("csharp/")[1];
      }

      if (subPath.contains("python/") && "Python marathon".equals(questTitle)) {
         subPath = subPath.split("python/")[1];
      }

      if ("Java marathon".equalsIgnoreCase(questTitle) && subPath.contains("marathon/")) {
         int startIndex = subPath.indexOf("marathon");
         subPath = subPath.substring(startIndex);
      }

      return subPath;
   }

   private static boolean isBinaryFile(Path file) {
      return TaskFileBytes.isDoubleBase64V1(file);
   }

   public record CollectedV2(
      List<TaskRunBodyV2.File> files,
      List<String> sizeLimited,
      List<String> tooBig,
      List<String> badNames,
      List<String> casePairs,
      List<String> overBudget,
      List<RunTexts.Sent> largest,
      List<SentFile> sent
   ) {
      public CollectedV2(List<TaskRunBodyV2.File> files, List<String> sizeLimited, List<String> tooBig, List<String> badNames, List<String> casePairs) {
         this(files, sizeLimited, tooBig, badNames, casePairs, List.of(), List.of(), List.of());
      }
   }

   record Sent(TaskRunBodyV2.File file, String relative, long modified, boolean binary, String full, SentFile signed) {
      Sent(TaskRunBodyV2.File file, String relative, long modified) {
         this(file, relative, modified, false, file == null ? null : file.path, null);
      }
   }

   public record Source(Path sourceFilesPath, Supplier<String> sessionLogDirectory, SentSolutionFiles.VfsContent vfs, Logger log) {
   }
}
