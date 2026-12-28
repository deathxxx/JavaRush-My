package com.homework.plugin.task;

import com.homework.plugin.ui.HtmlSafeText;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public final class OpenWorkbooks {
   static final List<String> EXTENSIONS = List.of("xlsx", "xlsm", "xls");
   static final String OWNER = "~$";

   private OpenWorkbooks() {
   }

   public static boolean appliesTo(TaskProfile row) {
      return row.tools().stream().anyMatch(need -> need.tool() == TaskProfile.Tool.EXCEL);
   }

   public static List<String> open(Collection<String> names) {
      List<String> books = new ArrayList<>();
      List<String> owned = new ArrayList<>();

      for (String name : names) {
         if (name != null) {
            if (isWorkbook(name)) {
               books.add(name);
            } else if (name.startsWith("~$") && isWorkbook(name.substring("~$".length()))) {
               owned.add(name.substring("~$".length()));
            }
         }
      }

      Set<String> open = new LinkedHashSet<>();

      for (String owner : owned) {
         open.addAll(booksOf(owner, books));
      }

      List<String> ordered = new ArrayList<>();

      for (String book : books) {
         if (open.contains(book) && !ordered.contains(book)) {
            ordered.add(book);
         }
      }

      return ordered;
   }

   private static List<String> booksOf(String owner, List<String> books) {
      for (String book : books) {
         if (book.equals(owner)) {
            return List.of(book);
         }
      }

      List<String> found = new ArrayList<>();

      for (String book : books) {
         if (book.equalsIgnoreCase(owner)) {
            found.add(book);
         }
      }

      if (!found.isEmpty()) {
         return found;
      }

      for (String book : books) {
         String shortName = shortOwnerName(book);
         if (shortName != null && shortName.equalsIgnoreCase(owner)) {
            found.add(book);
         }
      }

      return found;
   }

   static String shortOwnerName(String book) {
      int dot = book.lastIndexOf(46);
      int base = dot < 0 ? book.length() : dot;
      if (base >= 8) {
         return book.substring(2);
      } else {
         return base == 7 ? book.substring(1) : null;
      }
   }

   static boolean isWorkbook(String name) {
      if (name.startsWith("~$")) {
         return false;
      }

      int dot = name.lastIndexOf(46);
      return dot > 0 && EXTENSIONS.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
   }

   public static List<Path> inFolder(final Path root, final Predicate<Path> skipsFolder) throws IOException {
      final Map<Path, List<String>> namesByFolder = new LinkedHashMap<>();
      Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
         public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
            if (!dir.equals(root) && skipsFolder.test(dir)) {
               return FileVisitResult.SKIP_SUBTREE;
            }

            namesByFolder.put(dir, new ArrayList<>());
            return FileVisitResult.CONTINUE;
         }

         public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
            if (!attrs.isDirectory()) {
               namesByFolder.computeIfAbsent(file.getParent(), any -> new ArrayList<>()).add(file.getFileName().toString());
            }

            return FileVisitResult.CONTINUE;
         }

         public FileVisitResult visitFileFailed(Path file, IOException failure) {
            return FileVisitResult.CONTINUE;
         }
      });
      List<Path> open = new ArrayList<>();

      for (Entry<Path, List<String>> folder : namesByFolder.entrySet()) {
         for (String book : open(folder.getValue())) {
            open.add(root.relativize(folder.getKey().resolve(book)));
         }
      }

      open.sort(Comparator.<Path, String>comparing(bookx -> bookx.toString().toLowerCase(Locale.ROOT)).thenComparing(Path::toString));
      return open;
   }

   static String text(String one, String many, List<Path> books, String keys, UnaryOperator<String> escape) {
      List<String> names = new ArrayList<>();

      for (Path book : books) {
         names.add(escape.apply(book.toString().replace('\\', '/')));
      }

      return String.format(form(one, many, books), String.join(", ", names), keys);
   }

   static String form(String one, String many, List<Path> books) {
      return books.size() == 1 ? one : many;
   }

   public static OpenWorkbooks.Balloon onValidate(Path folder, Predicate<Path> skipsFolder, Function<String, String> dictionary, boolean mac) throws IOException {
      return balloon(dictionary, inFolder(folder, skipsFolder), mac);
   }

   static OpenWorkbooks.Balloon balloon(Function<String, String> dictionary, List<Path> books, boolean mac) {
      if (books.isEmpty()) {
         return null;
      }

      String title = form(dictionary.apply("workbook.open.title"), dictionary.apply("workbook.open.title.many"), books);
      String keys = dictionary.apply(mac ? "workbook.open.save.mac" : "workbook.open.save");
      String text = text(dictionary.apply("workbook.open"), dictionary.apply("workbook.open.many"), books, keys, HtmlSafeText::escape);
      return new OpenWorkbooks.Balloon(List.copyOf(books), title, text);
   }

   public record Balloon(List<Path> books, String title, String text) {
   }
}
