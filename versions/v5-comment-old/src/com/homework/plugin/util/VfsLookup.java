package com.homework.plugin.util;

import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;

public final class VfsLookup {
   private VfsLookup() {
   }

   public static VirtualFile refreshAndFind(Path path) {
      return WriteIntent.compute(() -> VirtualFileManager.getInstance().refreshAndFindFileByNioPath(path));
   }

   public static boolean isStale(VirtualFile file, Path path) {
      return file != null && staleAgainstDisk(file.getTimeStamp(), file.getLength(), path);
   }

   static boolean staleAgainstDisk(long vfsStamp, long vfsLength, Path path) {
      if (path == null) {
         return false;
      }

      try {
         BasicFileAttributes disk = Files.readAttributes(path, BasicFileAttributes.class);
         return stale(vfsStamp, vfsLength, disk.lastModifiedTime().toMillis(), disk.size());
      } catch (IOException | RuntimeException unreadable) {
         return false;
      }
   }

   static boolean stale(long vfsStamp, long vfsLength, long diskStamp, long diskLength) {
      return vfsStamp != diskStamp || vfsLength != diskLength;
   }

   public static void refreshNow(VirtualFile file) {
      if (file != null) {
         WriteIntent.run(() -> file.refresh(false, false));
      }
   }

   public static void refreshLater(VirtualFile file) {
      if (file != null) {
         file.refresh(true, false);
      }
   }
}
