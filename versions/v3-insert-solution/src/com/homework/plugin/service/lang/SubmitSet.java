package com.homework.plugin.service.lang;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

public record SubmitSet(
   String name,
   List<SubmitSet.ClosedDir> closedDirs,
   boolean walkSkipsClosed,
   List<SubmitSet.Rule> refused,
   Set<String> extraBinary,
   long sizeLimit,
   List<SubmitSet.Rule> anySize,
   boolean readsFromDisk,
   List<SubmitSet.Stage> order
) {
   public static final long NO_LIMIT = -1L;
   public static final SubmitSet.Rule EDITOR_LEFTOVERS = SubmitSet.Rule.of(
      "*~", "*.swp", "*.swo", "*.swn", "*.tmp", "*.bak", "*.orig", "*.rej", "*___jb_*", "#?*#", ".#*"
   );
   public static final Set<String> PYTHON_ENVIRONMENT_DIRS = Set.of("site-packages", "__pycache__");
   public static final String PYVENV_CFG = "pyvenv.cfg";

   public SubmitSet(
      String name,
      List<SubmitSet.ClosedDir> closedDirs,
      boolean walkSkipsClosed,
      List<SubmitSet.Rule> refused,
      Set<String> extraBinary,
      long sizeLimit,
      List<SubmitSet.Rule> anySize,
      boolean readsFromDisk,
      List<SubmitSet.Stage> order
   ) {
      if (name != null && !name.isBlank()) {
         closedDirs = List.copyOf(closedDirs);
         refused = List.copyOf(refused);
         extraBinary = Set.copyOf(extraBinary);
         anySize = List.copyOf(anySize);
         order = List.copyOf(order);

         for (String extension : extraBinary) {
            if (extension.isEmpty() || extension.contains(".") || !extension.equals(extension.toLowerCase(Locale.ROOT))) {
               throw new IllegalArgumentException(name + ": расширение двоичного — строчными и без точки: " + extension);
            }
         }

         if (sizeLimit == -1L ? anySize.isEmpty() : sizeLimit > 0L) {
            if (!order.isEmpty()) {
               long rest = order.stream().filter(stagex -> stagex.kind() == SubmitSet.Stage.Kind.REST).count();
               long session = order.stream().filter(stagex -> stagex.kind() == SubmitSet.Stage.Kind.SESSION_LOG).count();
               if (rest != 1L || session > 1L) {
                  throw new IllegalArgumentException(name + ": в порядке ровно один хвост и не больше одной ступени журнала");
               }

               Set<String> names = new HashSet<>();

               for (SubmitSet.Stage stage : order) {
                  if (!names.add(stage.name())) {
                     throw new IllegalArgumentException(name + ": ступень повторяется: " + stage.name());
                  }
               }
            }

            if (order.stream().anyMatch(SubmitSet.Stage::usesSessionLog) && sizeLimit == -1L) {
               throw new IllegalArgumentException(name + ": журнал сессии в порядке — только у набора с пределом размера");
            }

            for (SubmitSet.ClosedDir dir : closedDirs) {
               if (!walkSkipsClosed && !dir.mask().anywhere()) {
                  throw new IllegalArgumentException(name + ": папка от корня закрывается только обходом: " + dir.mask());
               }
            }

            this.name = name;
            this.closedDirs = closedDirs;
            this.walkSkipsClosed = walkSkipsClosed;
            this.refused = refused;
            this.extraBinary = extraBinary;
            this.sizeLimit = sizeLimit;
            this.anySize = anySize;
            this.readsFromDisk = readsFromDisk;
            this.order = order;
         } else {
            throw new IllegalArgumentException(name + ": «при любом размере» — только у набора с пределом, предел — больше нуля");
         }
      } else {
         throw new IllegalArgumentException("у набора нет имени");
      }
   }

   public static SubmitSet.Builder builder(String name) {
      return new SubmitSet.Builder(name);
   }

   public boolean capsSize() {
      return this.sizeLimit != -1L;
   }

   public boolean knowsSessionLog() {
      return this.capsSize() || this.refused.stream().anyMatch(SubmitSet.Rule::usesSessionLog);
   }

   public boolean closesDirectoryNamed(String directoryName) {
      if (directoryName == null) {
         return false;
      }

      String[] name = new String[]{directoryName.toLowerCase(Locale.ROOT)};
      if (PYTHON_ENVIRONMENT_DIRS.contains(name[0])) {
         return true;
      }

      for (SubmitSet.ClosedDir dir : this.closedDirs) {
         if (dir.mask().anywhere() && dir.mask().matches(name, null)) {
            return true;
         }
      }

      return false;
   }

   public boolean skipsDirectory(String directoryName) {
      return this.walkSkipsClosed && this.closesDirectoryNamed(directoryName);
   }

   public boolean closesByPath(String[] lowered, Predicate<SubmitSet.Signature> signature) {
      return this.closesByPath(lowered, signature, false);
   }

   public boolean hidesEntryPoint(String[] lowered, Predicate<SubmitSet.Signature> signature) {
      return this.closesByPath(lowered, signature, true);
   }

   private boolean closesByPath(String[] lowered, Predicate<SubmitSet.Signature> signature, boolean forEntryPoint) {
      if (this.walkSkipsClosed && (lowered.length != 1 || !lowered[0].isEmpty())) {
         for (SubmitSet.ClosedDir dir : this.closedDirs) {
            if (!dir.mask().anywhere() && (!forEntryPoint || !dir.onlyUnsent())) {
               if (dir.mask().matches(lowered, null)) {
                  return true;
               }

               if (dir.deeperIf() != null && dir.mask().lastSegmentMatches(lowered[lowered.length - 1], null) && signature.test(dir.deeperIf())) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public boolean skipsPythonEnvironment(String[] lowered, BooleanSupplier hasPyvenvCfg) {
      if (lowered.length != 0 && (lowered.length != 1 || !lowered[0].isEmpty())) {
         for (int k = 1; k <= lowered.length; k++) {
            if (PYTHON_ENVIRONMENT_DIRS.contains(lowered[k - 1])) {
               return false;
            }

            for (SubmitSet.ClosedDir dir : this.closedDirs) {
               if (dir.mask().matches(lowered, k, null)) {
                  return false;
               }
            }
         }

         return hasPyvenvCfg.getAsBoolean();
      } else {
         return false;
      }
   }

   public boolean sendable(String[] lowered) {
      int segments = lowered.length;

      for (int k = 1; k < segments; k++) {
         if (PYTHON_ENVIRONMENT_DIRS.contains(lowered[k - 1])) {
            return false;
         }

         for (SubmitSet.ClosedDir dir : this.closedDirs) {
            if (dir.mask().matches(lowered, k, null)) {
               return false;
            }
         }
      }

      for (SubmitSet.Rule rule : this.refused) {
         if (!rule.usesSessionLog() && rule.matches(lowered, null)) {
            return false;
         }
      }

      return !EDITOR_LEFTOVERS.matches(new String[]{lowered[segments - 1]}, null);
   }

   public boolean inClosedFolder(String[] lowered) {
      for (int k = 1; k < lowered.length; k++) {
         if (PYTHON_ENVIRONMENT_DIRS.contains(lowered[k - 1])) {
            return true;
         }

         for (SubmitSet.ClosedDir dir : this.closedDirs) {
            if (dir.mask().matches(lowered, k, null)) {
               return true;
            }
         }
      }

      return false;
   }

   public boolean sessionLogAllows(String[] lowered, String sessionLogDirectory) {
      if (sessionLogDirectory == null) {
         return true;
      }

      String session = sessionLogDirectory.toLowerCase(Locale.ROOT);

      for (SubmitSet.Rule rule : this.refused) {
         if (rule.usesSessionLog() && rule.matches(lowered, session)) {
            return false;
         }
      }

      return true;
   }

   public boolean sendsAtAnySize(String[] lowered, String sessionLogDirectory) {
      String session = sessionLogDirectory == null ? null : sessionLogDirectory.toLowerCase(Locale.ROOT);

      for (SubmitSet.Rule rule : this.anySize) {
         if (rule.matches(lowered, session)) {
            return true;
         }
      }

      return false;
   }

   public boolean extraBinary(String fileName) {
      if (!this.extraBinary.isEmpty() && fileName != null) {
         int dot = fileName.lastIndexOf(46);
         return dot >= 0 && this.extraBinary.contains(fileName.substring(dot + 1).toLowerCase(Locale.ROOT));
      } else {
         return false;
      }
   }

   public int stageOf(String relativePath, String loweredSessionLog) {
      String[] segments = relativePath.toLowerCase(Locale.ROOT).split("/");
      int rest = -1;

      for (int i = 0; i < this.order.size(); i++) {
         SubmitSet.Stage stage = this.order.get(i);
         if (stage.kind() == SubmitSet.Stage.Kind.SESSION_LOG && loweredSessionLog != null) {
            for (int s = 0; s < segments.length - 1; s++) {
               if (segments[s].equals(loweredSessionLog)) {
                  return i;
               }
            }
         }

         if (stage.kind() == SubmitSet.Stage.Kind.REST) {
            rest = i;
         }
      }

      for (int i = 0; i < this.order.size(); i++) {
         SubmitSet.Stage stage = this.order.get(i);
         if (stage.kind() == SubmitSet.Stage.Kind.MASKS && stage.matches(segments, loweredSessionLog)) {
            return i;
         }
      }

      return rest;
   }

   public <T> List<T> inSendingOrder(List<T> items, List<String> relativePaths, String sessionLogDirectory) {
      if (this.order.isEmpty()) {
         return items;
      }

      if (items.size() != relativePaths.size()) {
         throw new IllegalArgumentException(items.size() + " files, " + relativePaths.size() + " paths");
      }

      String session = sessionLogDirectory == null ? null : sessionLogDirectory.toLowerCase(Locale.ROOT);
      int[] stages = new int[items.size()];
      List<Integer> indices = new ArrayList<>(items.size());

      for (int i = 0; i < items.size(); i++) {
         stages[i] = this.stageOf(relativePaths.get(i), session);
         indices.add(i);
      }

      indices.sort(Comparator.<Integer>comparingInt(ix -> stages[ix]).thenComparingInt(ix -> depth(relativePaths.get(ix))).thenComparing(relativePaths::get));
      List<T> sorted = new ArrayList<>(items.size());

      for (int i : indices) {
         sorted.add(items.get(i));
      }

      return sorted;
   }

   private static int depth(String relativePath) {
      int depth = 0;

      for (int i = 0; i < relativePath.length(); i++) {
         if (relativePath.charAt(i) == '/') {
            depth++;
         }
      }

      return depth;
   }

   public List<PathMask> masks() {
      List<PathMask> all = new ArrayList<>();
      this.closedDirs.forEach(dir -> all.add(dir.mask()));
      this.refused.forEach(rule -> rule.addMasksTo(all));
      this.anySize.forEach(rule -> rule.addMasksTo(all));
      this.order.forEach(stage -> stage.rules().forEach(rule -> rule.addMasksTo(all)));
      return all;
   }

   public static final class Builder {
      private final String name;
      private final List<SubmitSet.ClosedDir> closedDirs = new ArrayList<>();
      private boolean walkSkipsClosed = true;
      private final List<SubmitSet.Rule> refused = new ArrayList<>();
      private final Set<String> extraBinary = new HashSet<>();
      private long sizeLimit = -1L;
      private final List<SubmitSet.Rule> anySize = new ArrayList<>();
      private boolean readsFromDisk;
      private final List<SubmitSet.Stage> order = new ArrayList<>();

      private Builder(String name) {
         this.name = name;
      }

      public SubmitSet.Builder closedAnywhere(String... names) {
         for (String mask : names) {
            PathMask parsed = PathMask.of(mask);
            if (!parsed.anywhere()) {
               throw new IllegalArgumentException("папка на любой глубине — имя без /: " + mask);
            }

            this.closedDirs.add(new SubmitSet.ClosedDir(parsed, null));
         }

         return this;
      }

      public SubmitSet.Builder closedFromRoot(String mask) {
         return this.closedFromRoot(mask, null);
      }

      public SubmitSet.Builder closedFromRoot(String mask, SubmitSet.Signature deeperIf) {
         return this.fromRoot(mask, deeperIf, false);
      }

      public SubmitSet.Builder unsentFromRoot(String mask) {
         return this.fromRoot(mask, null, true);
      }

      public SubmitSet.Builder closedAtAnyDepth(String mask) {
         if (!mask.startsWith("**/")) {
            throw new IllegalArgumentException("путь на любой глубине — с **/ в начале: " + mask);
         }

         this.closedDirs.add(new SubmitSet.ClosedDir(PathMask.of(mask), null, false));
         return this;
      }

      private SubmitSet.Builder fromRoot(String mask, SubmitSet.Signature deeperIf, boolean onlyUnsent) {
         PathMask parsed = PathMask.of(mask);
         if (!mask.startsWith("/")) {
            throw new IllegalArgumentException("папка от корня — путь с / в начале: " + mask);
         }

         this.closedDirs.add(new SubmitSet.ClosedDir(parsed, deeperIf, onlyUnsent));
         return this;
      }

      public SubmitSet.Builder walkOpensClosed() {
         this.walkSkipsClosed = false;
         return this;
      }

      public SubmitSet.Builder refuse(SubmitSet.Rule... rules) {
         this.refused.addAll(List.of(rules));
         return this;
      }

      public SubmitSet.Builder binary(String... extensions) {
         this.extraBinary.addAll(List.of(extensions));
         return this;
      }

      public SubmitSet.Builder sizeLimit(long bytes, SubmitSet.Rule... anySizeRules) {
         this.sizeLimit = bytes;
         this.anySize.addAll(List.of(anySizeRules));
         return this;
      }

      public SubmitSet.Builder readsFromDisk() {
         this.readsFromDisk = true;
         return this;
      }

      public SubmitSet.Builder order(SubmitSet.Stage... stages) {
         this.order.addAll(List.of(stages));
         return this;
      }

      public SubmitSet build() {
         return new SubmitSet(
            this.name, this.closedDirs, this.walkSkipsClosed, this.refused, this.extraBinary, this.sizeLimit, this.anySize, this.readsFromDisk, this.order
         );
      }
   }

   public record ClosedDir(PathMask mask, SubmitSet.Signature deeperIf, boolean onlyUnsent) {
      public ClosedDir {
         Objects.requireNonNull(mask, "mask");
         if (mask.usesSessionLog()) {
            throw new IllegalArgumentException("каталог журнала не закрывается маской папки: " + mask);
         }

         if (deeperIf != null && mask.anywhere()) {
            throw new IllegalArgumentException("признак «глубже» — только у папки от корня: " + mask);
         }

         if (onlyUnsent && mask.anywhere()) {
            throw new IllegalArgumentException("«только не уходит» — только у папки от корня: " + mask);
         }
      }

      public ClosedDir(PathMask mask, SubmitSet.Signature deeperIf) {
         this(mask, deeperIf, false);
      }
   }

   public record Rule(List<PathMask> masks, List<PathMask> except) {
      public Rule {
         masks = List.copyOf(masks);
         except = List.copyOf(except);
         if (masks.isEmpty()) {
            throw new IllegalArgumentException("у правила нет масок");
         }
      }

      public static SubmitSet.Rule of(String... masks) {
         return new SubmitSet.Rule(parse(masks), List.of());
      }

      public SubmitSet.Rule except(String... masks) {
         List<PathMask> all = new ArrayList<>(this.except);
         all.addAll(parse(masks));
         return new SubmitSet.Rule(this.masks, all);
      }

      public boolean matches(String[] lowered, String loweredSessionLog) {
         boolean hit = false;

         for (PathMask mask : this.masks) {
            if (mask.matches(lowered, loweredSessionLog)) {
               hit = true;
               break;
            }
         }

         if (!hit) {
            return false;
         }

         for (PathMask mask : this.except) {
            if (mask.matches(lowered, loweredSessionLog)) {
               return false;
            }
         }

         return true;
      }

      public boolean usesSessionLog() {
         for (PathMask mask : this.masks) {
            if (mask.usesSessionLog()) {
               return true;
            }
         }

         for (PathMask mask : this.except) {
            if (mask.usesSessionLog()) {
               return true;
            }
         }

         return false;
      }

      void addMasksTo(List<PathMask> all) {
         all.addAll(this.masks);
         all.addAll(this.except);
      }

      private static List<PathMask> parse(String... masks) {
         List<PathMask> parsed = new ArrayList<>(masks.length);

         for (String mask : masks) {
            parsed.add(PathMask.of(mask));
         }

         return parsed;
      }
   }

   public enum Signature {
      POLKA_SHOP;

      public boolean holds(Path dir) {
         return SolutionFileFilter.isPolkaShop(dir);
      }
   }

   public record Stage(String name, SubmitSet.Stage.Kind kind, List<SubmitSet.Rule> rules) {
      public Stage {
         Objects.requireNonNull(name, "name");
         Objects.requireNonNull(kind, "kind");
         rules = List.copyOf(rules);
         if (kind == SubmitSet.Stage.Kind.MASKS == rules.isEmpty()) {
            throw new IllegalArgumentException("правила — у ступени по маскам, и только у неё: " + name);
         }
      }

      public static SubmitSet.Stage of(String name, SubmitSet.Rule... rules) {
         return new SubmitSet.Stage(name, SubmitSet.Stage.Kind.MASKS, List.of(rules));
      }

      public static SubmitSet.Stage sessionLog() {
         return new SubmitSet.Stage("session-log", SubmitSet.Stage.Kind.SESSION_LOG, List.of());
      }

      public static SubmitSet.Stage rest() {
         return new SubmitSet.Stage("rest", SubmitSet.Stage.Kind.REST, List.of());
      }

      boolean matches(String[] lowered, String loweredSessionLog) {
         for (SubmitSet.Rule rule : this.rules) {
            if (rule.matches(lowered, loweredSessionLog)) {
               return true;
            }
         }

         return false;
      }

      boolean usesSessionLog() {
         return this.kind == SubmitSet.Stage.Kind.SESSION_LOG || this.rules.stream().anyMatch(SubmitSet.Rule::usesSessionLog);
      }

      public enum Kind {
         MASKS,
         SESSION_LOG,
         REST;
      }
   }
}
