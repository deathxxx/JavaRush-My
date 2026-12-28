package com.homework.plugin.service;

import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.projectRoots.SdkModificator;
import com.intellij.openapi.roots.OrderRootType;
import com.intellij.openapi.util.SystemInfo;
import com.intellij.util.system.CpuArch;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.jetbrains.jps.model.java.JdkVersionDetector.JdkVersionInfo;

final class CorrettoChoice {
   static final Path ROSETTA_RUNTIME = Path.of("/Library/Apple/usr/libexec/oah/libRosettaRuntime");
   static final CorrettoChoice.Verdict INTEL_JDK_ON_APPLE_SILICON = CorrettoChoice.Verdict.OFFER_NATIVE;
   private static final String LATEST = "https://corretto.aws/downloads/latest/amazon-corretto-25-";
   static final int REQUIRED_FEATURE = 25;
   static final long LEFTOVER_AGE_MILLIS = TimeUnit.DAYS.toMillis(1L);
   static final String LINUX_ARCHIVE_PREFIX = "corretto-linux-";

   static boolean rosetta(CorrettoChoice.Os os, boolean emulated, Predicate<Path> isFile) {
      return os == CorrettoChoice.Os.MAC && (emulated || isFile.test(ROSETTA_RUNTIME));
   }

   private CorrettoChoice() {
   }

   static CpuArch jdkArch(CorrettoChoice.Os os, CpuArch process, boolean emulated) {
      if (os == CorrettoChoice.Os.WINDOWS) {
         return CpuArch.X86_64;
      }

      boolean arm = process == CpuArch.ARM64 || process == CpuArch.X86_64 && emulated;
      return arm ? CpuArch.ARM64 : CpuArch.X86_64;
   }

   static String url(CorrettoChoice.Os os, CpuArch process, boolean emulated) {
      String arch = jdkArch(os, process, emulated) == CpuArch.ARM64 ? "aarch64" : "x64";

      return switch (os) {
         case WINDOWS -> "https://corretto.aws/downloads/latest/amazon-corretto-25-" + arch + "-windows-jdk.zip";
         case MAC -> "https://corretto.aws/downloads/latest/amazon-corretto-25-" + arch + "-macos-jdk.tar.gz";
         case LINUX -> "https://corretto.aws/downloads/latest/amazon-corretto-25-" + arch + "-linux-jdk.tar.gz";
      };
   }

   static CorrettoChoice.Verdict verdict(JdkVersionInfo info, int requiredFeature, CorrettoChoice.Machine machine) {
      return info != null && info.version != null && info.version.isAtLeast(requiredFeature)
         ? move(machine.os(), info.arch, jdkArch(machine.os(), machine.process(), machine.emulated()), machine.rosetta())
         : CorrettoChoice.Verdict.REINSTALL;
   }

   static CorrettoChoice.Verdict move(CorrettoChoice.Os os, CpuArch installed, CpuArch wanted, boolean rosetta) {
      if (installed == CpuArch.X86_64 && wanted == CpuArch.ARM64) {
         return switch (os) {
            case WINDOWS -> CorrettoChoice.Verdict.KEEP;
            case MAC -> rosetta ? INTEL_JDK_ON_APPLE_SILICON : CorrettoChoice.Verdict.REINSTALL;
            case LINUX -> CorrettoChoice.Verdict.REINSTALL;
         };
      } else {
         return CorrettoChoice.Verdict.KEEP;
      }
   }

   static Path home(CorrettoChoice.Os os, Path unpacked) {
      return os == CorrettoChoice.Os.MAC ? unpacked.resolve("Contents").resolve("Home") : unpacked;
   }

   static <S> S replaceInTable(Supplier<? extends Collection<S>> table, S fresh, Function<S, ?> identity, Consumer<S> remove, Consumer<S> add) {
      Object id = identity.apply(fresh);
      sameId((Collection<S>)table.get(), fresh, id, identity).forEach(remove);
      Collection<S> after = (Collection<S>)table.get();
      List<S> left = sameId(after, fresh, id, identity);
      if (!left.isEmpty()) {
         return left.get(0);
      }

      if (after.stream().noneMatch(entry -> entry == fresh)) {
         add.accept(fresh);
      }

      return fresh;
   }

   private static <S> List<S> sameId(Collection<S> table, S fresh, Object id, Function<S, ?> identity) {
      List<S> found = new ArrayList<>();

      for (S entry : table) {
         if (entry != fresh && Objects.equals(identity.apply(entry), id)) {
            found.add(entry);
         }
      }

      return found;
   }

   static Sdk replaceInTable(Supplier<Sdk[]> table, Sdk fresh, Consumer<Sdk> remove, Consumer<Sdk> add) {
      return replaceInTable(() -> Arrays.asList(table.get()), fresh, sdk -> Arrays.asList(sdk.getName(), sdk.getSdkType().getName()), remove, add);
   }

   static void copyInto(SdkModificator target, Sdk fresh, OrderRootType[] types) {
      target.setHomePath(fresh.getHomePath());
      target.setVersionString(fresh.getVersionString());
      target.removeAllRoots();

      for (OrderRootType type : types) {
         for (String url : fresh.getRootProvider().getUrls(type)) {
            target.addRoot(url, type);
         }
      }
   }

   static CorrettoChoice.Step step(CorrettoChoice.Verdict brand, boolean accepted, boolean muted) {
      return switch (brand) {
         case KEEP -> CorrettoChoice.Step.KEEP;
         case REINSTALL -> CorrettoChoice.Step.INSTALL;
         case OFFER_NATIVE -> accepted ? CorrettoChoice.Step.INSTALL : (muted ? CorrettoChoice.Step.KEEP : CorrettoChoice.Step.OFFER_NATIVE);
      };
   }

   static CorrettoChoice.Step decide(CorrettoChoice.Verdict brand, boolean accepted, boolean muted, Runnable offer, Runnable install) {
      CorrettoChoice.Step step = step(brand, accepted, muted);
      switch (step) {
         case KEEP:
         default:
            break;
         case OFFER_NATIVE:
            offer.run();
            break;
         case INSTALL:
            install.run();
      }

      return step;
   }

   static Path reusable(String brandHome, String lastHome, Function<Path, JdkVersionInfo> readInfo, Predicate<Path> isFile, CorrettoChoice.Machine machine) {
      if (brandHome == null && lastHome != null && !lastHome.isBlank()) {
         Path home;
         JdkVersionInfo info;
         try {
            home = Path.of(lastHome);
            info = readInfo.apply(home);
         } catch (RuntimeException e) {
            return null;
         }

         if (verdict(info, 25, machine) != CorrettoChoice.Verdict.KEEP) {
            return null;
         } else {
            return isFile.test(home.resolve("bin").resolve(machine.os() == CorrettoChoice.Os.WINDOWS ? "java.exe" : "java")) ? home : null;
         }
      } else {
         return null;
      }
   }

   static CorrettoChoice.Retry retry(boolean hasSdk, JdkVersionInfo info, int requiredFeature, CorrettoChoice.Machine machine) {
      if (!hasSdk) {
         return CorrettoChoice.Retry.NOT_INSTALLED;
      }

      if (info != null && info.version != null && info.version.isAtLeast(requiredFeature)) {
         boolean intelOnArm = machine.os() != CorrettoChoice.Os.WINDOWS
            && info.arch == CpuArch.X86_64
            && jdkArch(machine.os(), machine.process(), machine.emulated()) == CpuArch.ARM64;
         if (!intelOnArm) {
            return CorrettoChoice.Retry.OUTDATED;
         } else {
            return machine.os() == CorrettoChoice.Os.MAC && machine.rosetta() ? CorrettoChoice.Retry.NOT_NATIVE : CorrettoChoice.Retry.NOT_INSTALLED;
         }
      } else {
         return CorrettoChoice.Retry.OUTDATED;
      }
   }

   static boolean isOurJdkDir(CorrettoChoice.Os os, String name) {
      if (name == null) {
         return false;
      }

      return switch (os) {
         case WINDOWS -> name.startsWith("jdk25");
         case MAC -> name.startsWith("amazon-corretto-25") && name.endsWith(".jdk");
         case LINUX -> name.startsWith("amazon-corretto-25");
      };
   }

   static String freeName(String name, Predicate<String> taken) {
      if (!taken.test(name)) {
         return name;
      }

      boolean bundle = name.endsWith(".jdk");
      String base = bundle ? name.substring(0, name.length() - ".jdk".length()) : name;

      for (int n = 2; n < 1000; n++) {
         String candidate = base + "-" + n + (bundle ? ".jdk" : "");
         if (!taken.test(candidate)) {
            return candidate;
         }
      }

      return null;
   }

   static Path jdkDir(CorrettoChoice.Os os, Path home) {
      return os == CorrettoChoice.Os.MAC
            && home.getNameCount() >= 3
            && home.getFileName().toString().equals("Home")
            && home.getParent().getFileName().toString().equals("Contents")
         ? home.getParent().getParent()
         : home;
   }

   static Path retiredDir(CorrettoChoice.Os os, Path sdks, String oldHome, Path freshHome) {
      if (os != CorrettoChoice.Os.WINDOWS && sdks != null && oldHome != null && !oldHome.isBlank()) {
         Path dir;
         try {
            dir = jdkDir(os, Path.of(oldHome).toAbsolutePath().normalize());
         } catch (InvalidPathException e) {
            return null;
         }

         Path root = sdks.toAbsolutePath().normalize();
         if (dir.getFileName() != null && root.equals(dir.getParent()) && isOurJdkDir(os, dir.getFileName().toString())) {
            return freshHome != null && freshHome.toAbsolutePath().normalize().startsWith(dir) ? null : dir;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   static boolean usedBy(Path dir, Collection<String> sdkHomes) {
      Path normalized = dir.toAbsolutePath().normalize();

      for (String home : sdkHomes) {
         if (home != null && !home.isBlank()) {
            try {
               if (Path.of(home).toAbsolutePath().normalize().startsWith(normalized)) {
                  return true;
               }
            } catch (InvalidPathException var6) {
            }
         }
      }

      return false;
   }

   static boolean listedIn(Path dir, Collection<String> tables, String userHome) {
      String path = slashes(dir.toAbsolutePath().normalize().toString());
      List<String> forms = new ArrayList<>(List.of(path));
      if (userHome != null && !userHome.isBlank()) {
         try {
            String home = slashes(Path.of(userHome).toAbsolutePath().normalize().toString());
            if (!home.isEmpty() && path.startsWith(home + "/")) {
               forms.add("$USER_HOME$" + path.substring(home.length()));
            }
         } catch (InvalidPathException var10) {
         }
      }

      for (String table : tables) {
         if (table != null) {
            String text = table.toLowerCase(Locale.ROOT);

            for (String form : forms) {
               if (containsWhole(text, form.toLowerCase(Locale.ROOT)) || containsWhole(text, xmlEscaped(form).toLowerCase(Locale.ROOT))) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static String slashes(String path) {
      String forward = path.replace('\\', '/');
      return forward.endsWith("/") ? forward.substring(0, forward.length() - 1) : forward;
   }

   private static String xmlEscaped(String text) {
      return text.replace("&", "&amp;").replace("\"", "&quot;").replace("'", "&apos;").replace("<", "&lt;").replace(">", "&gt;");
   }

   private static boolean containsWhole(String text, String path) {
      for (int at = text.indexOf(path); at >= 0; at = text.indexOf(path, at + 1)) {
         int end = at + path.length();
         if (end == text.length() || !continuesName(text.charAt(end))) {
            return true;
         }
      }

      return false;
   }

   private static boolean continuesName(char c) {
      return Character.isLetterOrDigit(c) || c == '-' || c == '.' || c == '_';
   }

   static boolean isLeftover(String name, long ageMillis) {
      return name != null && ageMillis >= LEFTOVER_AGE_MILLIS
         ? name.startsWith(".jdk-staging-") || name.startsWith("corretto-linux-") && name.endsWith(".tar.gz")
         : false;
   }

   record Machine(CorrettoChoice.Os os, CpuArch process, boolean emulated, boolean rosetta) {
      static CorrettoChoice.Machine current() {
         return of(
            CorrettoChoice.Os.of(SystemInfo.isWindows, SystemInfo.isMac),
            CpuArch.fromString(System.getProperty("os.arch")),
            CpuArch.isEmulated(),
            x$0 -> Files.isRegularFile(x$0)
         );
      }

      static CorrettoChoice.Machine of(CorrettoChoice.Os os, CpuArch process, boolean emulated, Predicate<Path> isFile) {
         return new CorrettoChoice.Machine(os, process, emulated, CorrettoChoice.rosetta(os, emulated, isFile));
      }
   }

   enum Os {
      WINDOWS,
      MAC,
      LINUX;

      static CorrettoChoice.Os of(boolean windows, boolean mac) {
         return windows ? WINDOWS : (mac ? MAC : LINUX);
      }
   }

   enum Retry {
      NOT_INSTALLED,
      OUTDATED,
      NOT_NATIVE,
      FOR_COURSE;
   }

   enum Step {
      KEEP,
      OFFER_NATIVE,
      INSTALL;
   }

   enum Verdict {
      KEEP,
      REINSTALL,
      OFFER_NATIVE;
   }
}
