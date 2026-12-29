package com.homework.plugin.panel;

import com.homework.plugin.ui.HtmlSafeText;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RequirementText {
   static final String DEFAULT_COLOR = "text-orange";
   private static final Pattern CODE_SPAN = Pattern.compile("<span\\s+class\\s*=\\s*\"([^\"]*\\bcode\\b[^\"]*)\"\\s*>(.*?)</span>", 32);
   private static final Pattern TAG = Pattern.compile("<[^>]*>");
   private static final Pattern LATIN = Pattern.compile("[A-Za-z]");
   private static final Pattern ENTITY = Pattern.compile("&(?:[A-Za-z][A-Za-z0-9]{0,11}|#[0-9]{1,7}|#[xX][0-9A-Fa-f]{1,6});");
   private static final Pattern BACKTICKED = Pattern.compile("(`{3}|`)([^`\\n]+?)\\1");
   private static final Pattern FENCE_LANGUAGE = Pattern.compile(
      "^(?:html|css|json|xml|yaml|mermaid|graphql|python|java|kotlin|javascript|js|typescript|ts|sql|bash|sh|shell|go|swift|cpp|csharp|kql|text)\\s+(?=\\S)"
   );
   private static final Set<String> PROSE_WORDS = Set.of(
      "a",
      "an",
      "the",
      "to",
      "for",
      "in",
      "if",
      "and",
      "is",
      "from",
      "of",
      "or",
      "on",
      "at",
      "as",
      "it",
      "by",
      "with",
      "not",
      "be",
      "all",
      "one",
      "this",
      "that",
      "then",
      "when",
      "while",
      "else",
      "new",
      "no",
      "do",
      "und",
      "die",
      "der",
      "das",
      "la",
      "le",
      "el",
      "et",
      "per",
      "con",
      "en",
      "di"
   );

   private RequirementText() {
   }

   public static Map<String, String> codeWordsOf(String conditionHtml) {
      Map<String, String> words = new LinkedHashMap<>();
      if (conditionHtml != null && conditionHtml.indexOf("code") >= 0) {
         Matcher matcher = CODE_SPAN.matcher(conditionHtml);

         while (matcher.find()) {
            String word = TAG.matcher(matcher.group(2)).replaceAll("").strip();
            String visible = ENTITY.matcher(word).replaceAll("x");
            if (visible.length() >= 2 && visible.length() <= 60 && LATIN.matcher(ENTITY.matcher(word).replaceAll("")).find() && !PROSE_WORDS.contains(word)) {
               words.putIfAbsent(word, colorOf(matcher.group(1)));
            }
         }

         return words;
      } else {
         return words;
      }
   }

   public static String highlight(String text, Map<String, String> words, boolean dark, String mono) {
      if (text != null && !text.isEmpty()) {
         StringBuilder out = new StringBuilder(text.length() + 64);
         Matcher backticks = BACKTICKED.matcher(text);

         int at;
         for (at = 0; backticks.find(); at = backticks.end()) {
            appendWithWords(out, text.substring(at, backticks.start()), words, dark, mono);
            String fence = backticks.group(1);
            String code = backticks.group(2);
            if (fence.length() == 3) {
               code = FENCE_LANGUAGE.matcher(code.strip()).replaceFirst("");
            }

            if (!code.equals(code.strip())) {
               appendCode(out, fence + code + fence, colorFor(code.strip(), words), dark, mono);
            } else {
               appendCode(out, code, colorFor(code, words), dark, mono);
            }
         }

         appendWithWords(out, text.substring(at), words, dark, mono);
         return out.toString();
      } else {
         return text == null ? "" : text;
      }
   }

   private static String colorFor(String code, Map<String, String> words) {
      for (Entry<String, String> word : words.entrySet()) {
         if (formsOf(word.getKey()).contains(code)) {
            return word.getValue();
         }
      }

      return "text-orange";
   }

   private static void appendWithWords(StringBuilder out, String part, Map<String, String> words, boolean dark, String mono) {
      if (!part.isEmpty()) {
         boolean[] taken = new boolean[part.length()];
         boolean[] insideEntity = new boolean[part.length() + 1];
         Matcher entities = ENTITY.matcher(part);

         while (entities.find()) {
            for (int i = entities.start() + 1; i < entities.end(); i++) {
               insideEntity[i] = true;
            }
         }

         List<int[]> found = new ArrayList<>();
         List<String> byLength = new ArrayList<>(words.keySet());
         byLength.sort(Comparator.comparingInt(String::length).reversed());

         for (String word : byLength) {
            for (String form : formsOf(word)) {
               int from = 0;

               int index;
               while ((index = part.indexOf(form, from)) >= 0) {
                  int end = index + form.length();
                  from = index + 1;
                  if (!insideEntity[index] && !insideEntity[end] && standsAlone(part, index, end) && !anyTaken(taken, index, end)) {
                     for (int i = index; i < end; i++) {
                        taken[i] = true;
                     }

                     found.add(new int[]{index, end, byLength.indexOf(word)});
                  }
               }
            }
         }

         found.sort(Comparator.comparingInt(range -> range[0]));
         int at = 0;

         for (int[] range : found) {
            out.append(HtmlSafeText.escape(part.substring(at, range[0])));
            appendCode(out, part.substring(range[0], range[1]), words.get(byLength.get(range[2])), dark, mono);
            at = range[1];
         }

         out.append(HtmlSafeText.escape(part.substring(at)));
      }
   }

   static List<String> formsOf(String word) {
      String quoted = word.replace("\"", "&quot;").replace("'", "&#39;");
      String raw = word.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&");
      List<String> forms = new ArrayList<>();

      for (String form : List.of(word, quoted, raw)) {
         if (!forms.contains(form)) {
            forms.add(form);
         }
      }

      return forms;
   }

   static boolean standsAlone(String text, int start, int end) {
      if (start > 0) {
         int before = text.codePointBefore(start);
         if (Character.isLetterOrDigit(before) || before == 95) {
            return false;
         }

         if (before == 46 && Character.isLetterOrDigit(text.codePointAt(start))) {
            return false;
         }
      }

      int last = text.codePointBefore(end);
      if ((Character.isLetterOrDigit(last) || last == 95) && end < text.length()) {
         int after = text.codePointAt(end);
         return !Character.isLetterOrDigit(after) && after != 95;
      } else {
         return true;
      }
   }

   private static boolean anyTaken(boolean[] taken, int from, int to) {
      for (int i = from; i < to; i++) {
         if (taken[i]) {
            return true;
         }
      }

      return false;
   }

   private static void appendCode(StringBuilder out, String code, String colorClass, boolean dark, String mono) {
      ConditionStyle.Colors colors = ConditionStyle.CLASSES.get(colorClass);
      if (colors == null) {
         colors = ConditionStyle.CLASSES.get("text-orange");
      }

      out.append("<font face=\"")
         .append(mono.replace("\"", ""))
         .append("\" color=\"")
         .append(dark ? colors.dark() : colors.light())
         .append("\">")
         .append(HtmlSafeText.escape(code))
         .append("</font>");
   }

   private static String colorOf(String classes) {
      for (String name : classes.trim().split("\\s+")) {
         if (ConditionStyle.CLASSES.containsKey(name)) {
            return name;
         }
      }

      return "text-orange";
   }
}
