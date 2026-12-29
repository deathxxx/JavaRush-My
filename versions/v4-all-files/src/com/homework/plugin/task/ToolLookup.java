package com.homework.plugin.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ToolLookup {
   static final Set<String> NODE_FAMILY = Set.of("node", "npm", "npx", "tsc");
   static final Set<String> FROM_TASK_MODULES = Set.of("tsc", "npx");
   static final Set<String> ONLY_FROM_TASK_MODULES = Set.of("tsc");
   static final String INSTALLER_POSTGRESQL = "19";
   private static final Pattern VARIABLE = Pattern.compile("%([^%;]+)%");
   private static final Pattern NUMBER = Pattern.compile("\\d+");

   private ToolLookup() {
   }

   public static String find(String tool, ToolLookup.Machine machine, String taskFolder) {
      if (tool != null && !tool.isBlank()) {
         if (isAbsolute(tool, machine.os())) {
            return machine.isFile().test(tool) ? tool : null;
         }

         if (machine.os() == ToolLookup.Os.WINDOWS && "bash".equals(tool)) {
            return ShellTerminal.findGitBash(machine.env(), machine.isFile());
         }

         for (String candidate : candidates(tool, machine, taskFolder)) {
            if (machine.isFile().test(candidate)) {
               return candidate;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   static List<String> candidates(String tool, ToolLookup.Machine machine, String taskFolder) {
      ToolLookup.Os os = machine.os();
      List<String> folders = new ArrayList<>();
      if (NODE_FAMILY.contains(tool)) {
         if (FROM_TASK_MODULES.contains(tool) && taskFolder != null && !taskFolder.isBlank()) {
            folders.add(join(os, taskFolder, "node_modules", ".bin"));
         }

         String brandNode = brandNode(machine);
         if (brandNode != null) {
            folders.add(brandNode);
         }

         List<String> userWrappers = addNodeFolders(folders, pathFolders(machine.userPath(), machine), machine);
         folders.addAll(pathFolders(machine.env().apply("PATH"), machine));
         folders.addAll(userWrappers);
         folders.addAll(knownNodePlaces(machine));
      } else {
         folders.addAll(pathFolders(machine.env().apply("PATH"), machine));
         folders.addAll(pathFolders(machine.userPath(), machine));
         folders.addAll(installerPlaces(tool, machine));
         folders.addAll(knownPlaces(tool, machine));
      }

      List<String> candidates = new ArrayList<>();
      Set<String> seen = new LinkedHashSet<>();

      for (String folder : folders) {
         if (seen.add(comparable(folder, os))) {
            for (String name : names(tool, os)) {
               candidates.add(join(os, folder, name));
            }
         }
      }

      return candidates;
   }

   static List<String> names(String tool, ToolLookup.Os os) {
      if (os == ToolLookup.Os.WINDOWS && !tool.contains(".")) {
         return switch (tool) {
            case "node" -> List.of("node.exe");
            case "npm", "npx", "tsc" -> List.of(tool + ".cmd");
            default -> List.of(tool + ".exe", tool + ".cmd", tool + ".bat");
         };
      } else {
         return List.of(tool);
      }
   }

   public static String fallbackName(String tool, ToolLookup.Os os) {
      return os == ToolLookup.Os.WINDOWS && !isAbsolute(tool, os) ? names(tool, os).get(0) : tool;
   }

   static String brandNode(ToolLookup.Machine machine) {
      if (machine.sharedDir() != null && !machine.sharedDir().isBlank() && machine.home() != null && !machine.home().isBlank()) {
         String node = join(machine.os(), machine.home(), machine.sharedDir(), "tools", "node");
         return machine.os() == ToolLookup.Os.WINDOWS ? node : join(machine.os(), node, "bin");
      } else {
         return null;
      }
   }

   static List<String> pathFolders(String path, ToolLookup.Machine machine) {
      List<String> folders = new ArrayList<>();
      if (path != null && !path.isBlank()) {
         ToolLookup.Os os = machine.os();

         for (String entry : path.split(Pattern.quote(os.pathSeparator()))) {
            String folder = unquote(entry.trim());
            if (os == ToolLookup.Os.WINDOWS) {
               folder = expand(folder, machine.env());
            }

            if (!folder.isEmpty() && !folder.contains("%") && isAbsolute(folder, os)) {
               folders.add(trimSeparators(folder, os));
            }
         }

         return folders;
      } else {
         return folders;
      }
   }

   static String expand(String value, Function<String, String> env) {
      Matcher matcher = VARIABLE.matcher(value);
      StringBuilder out = new StringBuilder();

      while (matcher.find()) {
         String replacement = env.apply(matcher.group(1));
         matcher.appendReplacement(out, Matcher.quoteReplacement(replacement != null ? replacement : matcher.group()));
      }

      matcher.appendTail(out);
      return out.toString();
   }

   private static List<String> knownNodePlaces(ToolLookup.Machine machine) {
      List<String> folders = new ArrayList<>();
      ToolLookup.Os os = machine.os();
      if (os == ToolLookup.Os.WINDOWS) {
         addUnder(folders, machine, "ProgramFiles", "nodejs");
         addUnder(folders, machine, "APPDATA", "npm");
         return folders;
      }

      if (os == ToolLookup.Os.MAC) {
         folders.add("/opt/homebrew/bin");
      }

      folders.add("/usr/local/bin");
      if (os == ToolLookup.Os.LINUX) {
         folders.add("/usr/bin");
      }

      folders.addAll(versioned(machine, inHome(machine, ".nvm", "versions", "node"), "bin"));
      String volta = inHome(machine, ".volta", "bin");
      if (volta != null) {
         folders.add(volta);
      }

      if (os == ToolLookup.Os.LINUX) {
         folders.add("/snap/bin");
         String lecture = inHome(machine, ".local", "node", "bin");
         if (lecture != null) {
            folders.add(lecture);
         }
      }

      return folders;
   }

   private static List<String> installerPlaces(String tool, ToolLookup.Machine machine) {
      List<String> folders = new ArrayList<>();
      ToolLookup.Os os = machine.os();
      if (os == ToolLookup.Os.WINDOWS) {
         addUnder(folders, machine, "USERPROFILE", ".local", "bin");
         if ("uv".equals(tool)) {
            addUnder(folders, machine, "LOCALAPPDATA", "Programs", "uv");
         }

         if ("git".equals(tool)) {
            addUnder(folders, machine, "ProgramFiles", "Git", "cmd");
            addUnder(folders, machine, "LOCALAPPDATA", "Programs", "Git", "cmd");
         }

         if ("psql".equals(tool)) {
            addUnder(folders, machine, "ProgramFiles", "PostgreSQL", "19", "bin");
         }

         return folders;
      } else {
         String local = inHome(machine, ".local", "bin");
         if (local != null) {
            folders.add(local);
         }

         if ("psql".equals(tool)) {
            folders.add(os == ToolLookup.Os.MAC ? "/Library/PostgreSQL/19/bin" : "/usr/lib/postgresql/19/bin");
         }

         return folders;
      }
   }

   private static List<String> knownPlaces(String tool, ToolLookup.Machine machine) {
      List<String> folders = new ArrayList<>();
      ToolLookup.Os os = machine.os();
      if (os == ToolLookup.Os.WINDOWS) {
         if ("py".equals(tool)) {
            addUnder(folders, machine, "LOCALAPPDATA", "Programs", "Python", "Launcher");
            addUnder(folders, machine, "SystemRoot");
         }

         if ("psql".equals(tool)) {
            String postgres = under(machine, "ProgramFiles", "PostgreSQL");
            if (postgres != null) {
               folders.addAll(versioned(machine, postgres, "bin"));
            }
         }

         if ("docker".equals(tool)) {
            addUnder(folders, machine, "ProgramFiles", "Docker", "Docker", "resources", "bin");
         }

         if ("php".equals(tool)) {
            String drive = machine.env().apply("SystemDrive");
            if (drive != null && drive.trim().matches("[A-Za-z]:")) {
               folders.add(drive.trim() + "\\php");
            }

            addUnder(folders, machine, "LOCALAPPDATA", "Programs", "php");
         }

         if ("composer".equals(tool)) {
            addUnder(folders, machine, "ProgramData", "ComposerSetup", "bin");
            addUnder(folders, machine, "APPDATA", "Composer", "vendor", "bin");
         }

         return folders;
      } else {
         if (os == ToolLookup.Os.MAC) {
            folders.add("/opt/homebrew/bin");
         }

         folders.add("/usr/local/bin");
         if (os == ToolLookup.Os.LINUX) {
            folders.add("/usr/bin");
            folders.add("/snap/bin");
         }

         folders.add("/bin");
         if ("psql".equals(tool)) {
            if (os == ToolLookup.Os.MAC) {
               folders.addAll(versioned(machine, "/Library/PostgreSQL", "bin"));
               folders.add("/Applications/Postgres.app/Contents/Versions/latest/bin");
               folders.add("/opt/homebrew/opt/libpq/bin");
            } else {
               folders.addAll(versioned(machine, "/usr/lib/postgresql", "bin"));
            }
         }

         if ("docker".equals(tool) && os == ToolLookup.Os.MAC) {
            folders.add("/Applications/Docker.app/Contents/Resources/bin");
            addInHome(folders, machine, ".docker", "bin");
            addInHome(folders, machine, "Applications", "Docker.app", "Contents", "Resources", "bin");
         }

         if (os == ToolLookup.Os.LINUX && "docker".equals(tool)) {
            addInHome(folders, machine, "bin");
         }

         if (os == ToolLookup.Os.LINUX && "kind".equals(tool)) {
            addInHome(folders, machine, "go", "bin");
         }

         if (os == ToolLookup.Os.MAC && "php".equals(tool)) {
            addInHome(folders, machine, "php");
         }

         return folders;
      }
   }

   static List<String> versioned(ToolLookup.Machine machine, String parent, String tail) {
      List<String> folders = new ArrayList<>();
      if (parent == null) {
         return folders;
      }

      List<String> versions = new ArrayList<>();

      for (String name : machine.subfolders().apply(parent)) {
         if (name != null && NUMBER.matcher(name).find()) {
            versions.add(name);
         }
      }

      versions.sort(Comparator.comparing(ToolLookup::versionKey, ToolLookup::compareVersions).reversed());

      for (String version : versions) {
         folders.add(join(machine.os(), parent, version, tail));
      }

      return folders;
   }

   private static List<Integer> versionKey(String name) {
      List<Integer> parts = new ArrayList<>();
      Matcher matcher = NUMBER.matcher(name);

      while (matcher.find()) {
         String digits = matcher.group();
         parts.add(digits.length() > 9 ? Integer.MAX_VALUE : Integer.parseInt(digits));
      }

      return parts;
   }

   private static int compareVersions(List<Integer> a, List<Integer> b) {
      for (int i = 0; i < Math.max(a.size(), b.size()); i++) {
         int x = i < a.size() ? a.get(i) : 0;
         int y = i < b.size() ? b.get(i) : 0;
         if (x != y) {
            return Integer.compare(x, y);
         }
      }

      return 0;
   }

   private static void addUnder(List<String> folders, ToolLookup.Machine machine, String variable, String... parts) {
      String folder = under(machine, variable, parts);
      if (folder != null) {
         folders.add(folder);
      }
   }

   private static String under(ToolLookup.Machine machine, String variable, String... parts) {
      String base = machine.env().apply(variable);
      if (base == null) {
         return null;
      }

      base = trimSeparators(unquote(base.trim()), machine.os());
      return !isAbsolute(base, machine.os()) ? null : join(machine.os(), base, parts);
   }

   private static void addInHome(List<String> folders, ToolLookup.Machine machine, String... parts) {
      String folder = inHome(machine, parts);
      if (folder != null) {
         folders.add(folder);
      }
   }

   private static String inHome(ToolLookup.Machine machine, String... parts) {
      return machine.home() != null && !machine.home().isBlank() ? join(machine.os(), machine.home(), parts) : null;
   }

   static boolean isAbsolute(String path, ToolLookup.Os os) {
      if (os != ToolLookup.Os.WINDOWS) {
         return path.startsWith("/");
      } else {
         return path.length() < 3 || !Character.isLetter(path.charAt(0)) || path.charAt(1) != ':' || path.charAt(2) != '\\' && path.charAt(2) != '/'
            ? path.startsWith("\\\\") && path.length() > 2
            : true;
      }
   }

   public static String parentOf(String path, ToolLookup.Os os) {
      if (path == null) {
         return null;
      } else {
         int slash = os == ToolLookup.Os.WINDOWS ? Math.max(path.lastIndexOf(92), path.lastIndexOf(47)) : path.lastIndexOf(47);
         if (slash < 0) {
            return null;
         } else if (slash == 0) {
            return path.substring(0, 1);
         } else {
            return os == ToolLookup.Os.WINDOWS && slash == 2 && path.charAt(1) == ':' ? path.substring(0, 3) : path.substring(0, slash);
         }
      }
   }

   public static String fileName(String path, ToolLookup.Os os) {
      String parent = parentOf(path, os);
      if (parent == null) {
         return path;
      }

      String rest = path.substring(parent.length());
      return !rest.startsWith("\\") && !rest.startsWith("/") ? rest : rest.substring(1);
   }

   static String comparable(String folder, ToolLookup.Os os) {
      String trimmed = trimSeparators(os == ToolLookup.Os.WINDOWS ? folder.replace('/', '\\') : folder, os);
      return os == ToolLookup.Os.WINDOWS ? trimmed.toLowerCase(Locale.ROOT) : trimmed;
   }

   static String join(ToolLookup.Os os, String folder, String... parts) {
      StringBuilder out = new StringBuilder(folder);

      for (String part : parts) {
         if (out.length() == 0 || out.charAt(out.length() - 1) != os.separator() && (os != ToolLookup.Os.WINDOWS || out.charAt(out.length() - 1) != '/')) {
            out.append(os.separator());
         }

         out.append(part);
      }

      return out.toString();
   }

   private static String unquote(String value) {
      return value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"") ? value.substring(1, value.length() - 1) : value;
   }

   static String trimSeparators(String path, ToolLookup.Os os) {
      String result = path;
      int keep = os == ToolLookup.Os.WINDOWS ? 3 : 1;

      while (result.length() > keep && (result.endsWith(String.valueOf(os.separator())) || os == ToolLookup.Os.WINDOWS && result.endsWith("/"))) {
         result = result.substring(0, result.length() - 1);
      }

      return result;
   }

   public static List<String> folders(List<String> programs, ToolLookup.Machine machine) {
      List<String> folders = new ArrayList<>();
      Set<String> seen = new LinkedHashSet<>();

      for (String program : programs) {
         String parent = parentOf(find(program, machine, null), machine.os());
         if (parent != null && seen.add(comparable(parent, machine.os()))) {
            folders.add(parent);
         }
      }

      return folders;
   }

   private static List<String> addNodeFolders(List<String> folders, List<String> userFolders, ToolLookup.Machine machine) {
      List<String> wrappers = new ArrayList<>();
      String node = names("node", machine.os()).get(0);

      for (String folder : userFolders) {
         if (machine.isFile().test(join(machine.os(), folder, node))) {
            folders.add(folder);
         } else {
            wrappers.add(folder);
         }
      }

      return wrappers;
   }

   public record Machine(
      ToolLookup.Os os,
      Function<String, String> env,
      String home,
      String sharedDir,
      String userPath,
      Predicate<String> isFile,
      Function<String, List<String>> subfolders
   ) {
   }

   public enum Os {
      WINDOWS,
      MAC,
      LINUX;

      public char separator() {
         return (char)(this == WINDOWS ? '\\' : '/');
      }

      public String pathSeparator() {
         return this == WINDOWS ? ";" : ":";
      }
   }
}
