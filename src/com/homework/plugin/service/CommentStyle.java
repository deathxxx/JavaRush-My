package com.homework.plugin.service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Comment syntax of a file, chosen by its extension. Line comments have an empty close. */
record CommentStyle(String open, String close) {
   private static final CommentStyle HASH = new CommentStyle("#", "");
   private static final CommentStyle SLASHES = new CommentStyle("//", "");
   private static final CommentStyle DASHES = new CommentStyle("--", "");
   private static final CommentStyle SEMICOLON = new CommentStyle(";", "");
   private static final CommentStyle REM = new CommentStyle("REM", "");
   private static final CommentStyle CSS = new CommentStyle("/*", "*/");
   private static final CommentStyle HTML = new CommentStyle("<!--", "-->");
   private static final Map<String, CommentStyle> BY_EXTENSION = new HashMap<>();
   private static final Map<String, CommentStyle> BY_NAME = new HashMap<>();

   static {
      register(BY_EXTENSION, HASH, "py pyi pyw sh bash zsh yml yaml toml rb pl r ps1 properties conf env gitignore dockerignore dockerfile mk");
      register(BY_EXTENSION, SLASHES, "java kt kts groovy gradle scala js mjs cjs jsx ts mts cts tsx c h cc cpp hpp cs go rs swift dart scss less jsonc json5");
      register(BY_EXTENSION, DASHES, "sql lua hs");
      register(BY_EXTENSION, SEMICOLON, "ini");
      register(BY_EXTENSION, REM, "bat cmd");
      register(BY_EXTENSION, CSS, "css");
      register(BY_EXTENSION, HTML, "html htm xhtml xml svg vue md");
      register(BY_NAME, HASH, "dockerfile makefile requirements.txt");
   }

   /** Null when the format has no comments (json, csv, txt) or is unknown. */
   static CommentStyle of(String path) {
      String name = path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
      CommentStyle byName = BY_NAME.get(name);
      return byName != null ? byName : BY_EXTENSION.get(name.substring(name.lastIndexOf('.') + 1));
   }

   /** "#___" is a comment already where comments start with "#"; elsewhere it is wrapped. */
   String separator(String separator) {
      return separator.startsWith(this.open) ? separator : this.open + " " + separator + (this.close.isEmpty() ? "" : " " + this.close);
   }

   /** Comments every line, or wraps the whole text where only block comments exist. Blank lines stay blank. */
   String comment(String text) {
      if (!this.close.isEmpty()) {
         return this.open + "\n" + this.withoutDelimiters(text.stripTrailing()) + "\n" + this.close + "\n";
      }

      // A leading "#!" has to stay the first line for the script to start.
      int start = text.startsWith("#!") ? (text.indexOf('\n') < 0 ? text.length() : text.indexOf('\n') + 1) : 0;
      return text.substring(0, start)
         + text.substring(start).lines().map(line -> line.isBlank() ? line : this.open + " " + line).collect(Collectors.joining("\n"))
         + (start < text.length() && text.endsWith("\n") ? "\n" : "");
   }

   boolean isCommented(String text) {
      String body = text.strip();
      return this.close.isEmpty()
         ? body.lines().allMatch(line -> line.isBlank() || line.stripLeading().startsWith(this.open))
         : body.isEmpty() || body.startsWith(this.open) && body.indexOf(this.close) == body.length() - this.close.length();
   }

   /** Comments inside the text would close the outer block too early, so their delimiters get a space. */
   private String withoutDelimiters(String text) {
      return this == CSS
         ? text.replace("*/", "* /")
         : text.replace("<!--", "<! --").replace("-->", "-- >").replace("--!>", "-- !>");
   }

   private static void register(Map<String, CommentStyle> styles, CommentStyle style, String names) {
      for (String name : names.split(" ")) {
         styles.put(name, style);
      }
   }
}
