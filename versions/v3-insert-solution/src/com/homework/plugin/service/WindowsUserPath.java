package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.util.SystemInfo;
import com.sun.jna.platform.win32.Advapi32Util;
import com.sun.jna.platform.win32.WinReg;
import java.util.logging.Level;

final class WindowsUserPath {
   static final String KEY = "Environment";
   static final String VALUE = "Path";

   private WindowsUserPath() {
   }

   static String read() {
      if (!SystemInfo.isWindows) {
         return null;
      }

      if (!RegExport.instead()) {
         try {
            if (!Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, "Environment", "Path")) {
               return null;
            }

            return Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, "Environment", "Path");
         } catch (LinkageError missing) {
            RegExport.useInstead(missing);
         } catch (RuntimeException failure) {
            ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class))
               .getLogger()
               .log(Level.INFO, "User Path was not read from the registry: " + failure);
            return null;
         }
      }

      return RegExport.read("HKCU\\Environment", "Path");
   }
}
