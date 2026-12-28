package com.homework.plugin.panel;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;

public final class ConditionStyle {
   static final Map<String, ConditionStyle.Colors> CLASSES = classes();
   private static final Pattern CLASS_ATTRIBUTE = Pattern.compile("class\\s*=\\s*\"([^\"]*)\"");

   private ConditionStyle() {
   }

   private static Map<String, ConditionStyle.Colors> classes() {
      Map<String, ConditionStyle.Colors> map = new LinkedHashMap<>();
      map.put("text-orange", new ConditionStyle.Colors("#ff6726", "#ee6109"));
      map.put("text-user", new ConditionStyle.Colors("#56b7ff", "#003cab"));
      map.put("text-green", new ConditionStyle.Colors("#2ca433", "#008000"));
      map.put("text-neon", new ConditionStyle.Colors("#6bfafe", "#00838a"));
      map.put("text-red", new ConditionStyle.Colors("#ff423f", "#ff0000"));
      map.put("text-yellow", new ConditionStyle.Colors("#ffdc1a", "#7d5a09"));
      map.put("text-gray", new ConditionStyle.Colors("#909296", "#8c939c"));
      map.put("text-viola", new ConditionStyle.Colors("#bc5cff", "#5500ab"));
      return map;
   }

   public static String flattenClasses(String html) {
      if (html != null && html.indexOf("class") >= 0) {
         Matcher matcher = CLASS_ATTRIBUTE.matcher(html);
         StringBuilder out = new StringBuilder();

         while (matcher.find()) {
            String[] names = matcher.group(1).trim().split("\\s+");
            boolean code = false;
            String color = null;

            for (String name : names) {
               if (name.equals("code")) {
                  code = true;
               } else if (CLASSES.containsKey(name)) {
                  color = name;
               }
            }

            String replacement;
            if (color != null) {
               replacement = "class=\"" + (code ? "code-" + color : color) + "\"";
            } else if (code) {
               replacement = "class=\"code\"";
            } else {
               replacement = matcher.group();
            }

            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
         }

         matcher.appendTail(out);
         return out.toString();
      } else {
         return html;
      }
   }

   public static HTMLEditorKit kit(boolean dark, String monoFamily) {
      final StyleSheet own = new StyleSheet();
      own.addStyleSheet(new HTMLEditorKit().getStyleSheet());

      for (String rule : css(dark, monoFamily).split("\n")) {
         if (!rule.isBlank()) {
            own.addRule(rule);
         }
      }

      return new HTMLEditorKit() {
         @Override
         public StyleSheet getStyleSheet() {
            return own;
         }
      };
   }

   public static String css(boolean dark, String monoFamily) {
      StringBuilder css = new StringBuilder();
      css.append(".code { font-family: '").append(monoFamily).append("'; }\n");
      css.append("code { font-family: '").append(monoFamily).append("'; }\n");
      css.append("pre { font-family: '").append(monoFamily).append("'; }\n");

      for (Entry<String, ConditionStyle.Colors> entry : CLASSES.entrySet()) {
         String color = dark ? entry.getValue().dark() : entry.getValue().light();
         css.append('.').append(entry.getKey()).append(" { color: ").append(color).append("; }\n");
         css.append(".code-").append(entry.getKey()).append(" { color: ").append(color).append("; font-family: '").append(monoFamily).append("'; }\n");
      }

      return css.toString();
   }

   record Colors(String dark, String light) {
   }
}
