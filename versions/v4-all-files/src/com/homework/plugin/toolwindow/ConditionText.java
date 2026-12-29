package com.homework.plugin.toolwindow;

import com.homework.plugin.client.dto.TaskValidationRequirementInfo;
import com.homework.plugin.panel.ConditionStyle;
import com.homework.plugin.task.Task;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.util.Set;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;

/** Builds the plain text of a task: title, condition, requirements. */
public final class ConditionText {
   private static final Set<HTML.Tag> PARAGRAPHS = Set.of(
      HTML.Tag.P, HTML.Tag.PRE, HTML.Tag.UL, HTML.Tag.OL, HTML.Tag.TABLE, HTML.Tag.BLOCKQUOTE,
      HTML.Tag.H1, HTML.Tag.H2, HTML.Tag.H3, HTML.Tag.H4, HTML.Tag.H5, HTML.Tag.H6
   );
   private static final Set<HTML.Tag> LINES = Set.of(HTML.Tag.DIV, HTML.Tag.LI, HTML.Tag.TR);

   private ConditionText() {
   }

   public static boolean isAvailable(Task task) {
      return task != null
         && (hasText(task.getConditionHtml()) || hasText(task.getCondition()) || task.getRequirements() != null && task.getRequirements().length > 0);
   }

   public static String of(Task task, String requirementsTitle) {
      String condition = hasText(task.getConditionHtml()) ? fromHtml(task.getConditionHtml()) : task.getCondition();
      return join(task.getTitle(), condition, requirementsTitle, task.getRequirements());
   }

   public static String markdown(Task task, String requirementsTitle) {
      String condition = hasText(task.getConditionHtml()) ? ConditionMarkdown.fromHtml(task.getConditionHtml()) : task.getCondition();
      StringBuilder out = new StringBuilder();
      if (hasText(task.getTitle())) {
         out.append("# ").append(ConditionMarkdown.escape(unescape(task.getTitle()).strip())).append("\n\n");
      }

      if (hasText(condition)) {
         out.append(condition.strip()).append("\n\n");
      }

      TaskValidationRequirementInfo[] requirements = task.getRequirements();
      if (requirements != null && requirements.length > 0) {
         out.append("## ").append(requirementsTitle).append("\n\n");

         for (int i = 0; i < requirements.length; i++) {
            out.append(i + 1).append(". ").append(ConditionMarkdown.escape(requirement(requirements[i]))).append('\n');
         }
      }

      return out.toString().strip() + "\n";
   }

   public static String html(Task task, String requirementsTitle) {
      String title = hasText(task.getTitle()) ? escapeHtml(unescape(task.getTitle()).strip()) : "";
      StringBuilder out = new StringBuilder("<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"UTF-8\">\n<title>").append(title).append("</title>\n<style>\n");
      out.append("body { max-width: 860px; margin: 24px auto; padding: 0 16px; font-family: sans-serif; line-height: 1.5; }\n");
      out.append("pre { background: #f5f5f5; padding: 12px; overflow-x: auto; }\n");
      out.append(ConditionStyle.css(false, "Consolas")).append("</style>\n</head>\n<body>\n");
      if (!title.isEmpty()) {
         out.append("<h1>").append(title).append("</h1>\n");
      }

      if (hasText(task.getConditionHtml())) {
         out.append(ConditionStyle.flattenClasses(task.getConditionHtml()).strip()).append('\n');
      } else if (hasText(task.getCondition())) {
         out.append("<div style=\"white-space: pre-wrap\">").append(escapeHtml(task.getCondition().strip())).append("</div>\n");
      }

      TaskValidationRequirementInfo[] requirements = task.getRequirements();
      if (requirements != null && requirements.length > 0) {
         out.append("<h2>").append(escapeHtml(requirementsTitle)).append("</h2>\n<ol>\n");

         for (TaskValidationRequirementInfo requirement : requirements) {
            out.append("<li>").append(escapeHtml(requirement(requirement))).append("</li>\n");
         }

         out.append("</ol>\n");
      }

      return out.append("</body>\n</html>\n").toString();
   }

   private static String requirement(TaskValidationRequirementInfo requirement) {
      return requirement.description == null ? "" : unescape(requirement.description).strip();
   }

   private static String escapeHtml(String text) {
      return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
   }

   static String join(String title, String condition, String requirementsTitle, TaskValidationRequirementInfo[] requirements) {
      StringBuilder out = new StringBuilder();
      if (hasText(title)) {
         out.append(unescape(title).strip()).append("\n\n");
      }

      if (hasText(condition)) {
         out.append(condition.strip()).append("\n\n");
      }

      if (requirements != null && requirements.length > 0) {
         out.append(requirementsTitle).append(":\n");

         for (int i = 0; i < requirements.length; i++) {
            String description = requirements[i].description;
            out.append(i + 1).append(". ").append(description == null ? "" : unescape(description).strip()).append('\n');
         }
      }

      return out.toString().strip();
   }

   static String fromHtml(String html) {
      StringBuilder out = new StringBuilder();
      HTMLEditorKit.ParserCallback callback = new HTMLEditorKit.ParserCallback() {
         @Override
         public void handleText(char[] data, int pos) {
            out.append(data);
         }

         @Override
         public void handleStartTag(HTML.Tag tag, MutableAttributeSet attributes, int pos) {
            this.breakAround(tag);
            if (tag == HTML.Tag.LI) {
               out.append("- ");
            } else if ((tag == HTML.Tag.TD || tag == HTML.Tag.TH) && !out.isEmpty() && out.charAt(out.length() - 1) != '\n') {
               out.append('\t');
            }
         }

         @Override
         public void handleEndTag(HTML.Tag tag, int pos) {
            this.breakAround(tag);
         }

         @Override
         public void handleSimpleTag(HTML.Tag tag, MutableAttributeSet attributes, int pos) {
            if (tag == HTML.Tag.BR) {
               out.append('\n');
            }
         }

         private void breakAround(HTML.Tag tag) {
            if (PARAGRAPHS.contains(tag)) {
               newLines(out, 2);
            } else if (LINES.contains(tag)) {
               newLines(out, 1);
            }
         }
      };

      try {
         new ParserDelegator().parse(new StringReader(html.replace("&apos;", "'")), callback, true);
      } catch (IOException e) {
         throw new UncheckedIOException(e);
      }

      return out.toString().replace('\u00A0', ' ').replaceAll("- \\n+", "- ").strip();
   }

   private static void newLines(StringBuilder out, int wanted) {
      int present = 0;

      while (present < out.length() && out.charAt(out.length() - 1 - present) == '\n') {
         present++;
      }

      if (present < out.length()) {
         out.append("\n".repeat(Math.max(0, wanted - present)));
      }
   }

   private static String unescape(String text) {
      return text.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&nbsp;", " ").replace("&amp;", "&");
   }

   private static boolean hasText(String text) {
      return text != null && !text.isBlank();
   }
}
