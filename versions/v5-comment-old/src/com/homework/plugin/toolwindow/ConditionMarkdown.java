package com.homework.plugin.toolwindow;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;

/** Converts the HTML of a task condition to Markdown. */
final class ConditionMarkdown extends HTMLEditorKit.ParserCallback {
   private static final Map<HTML.Tag, String> HEADINGS = Map.of(
      HTML.Tag.H1, "## ", HTML.Tag.H2, "## ", HTML.Tag.H3, "### ", HTML.Tag.H4, "#### ", HTML.Tag.H5, "##### ", HTML.Tag.H6, "###### "
   );
   private final StringBuilder out = new StringBuilder();
   private final Deque<Inline> inlines = new ArrayDeque<>();
   /** Next number of every open list; -1 for a bulleted one. */
   private final Deque<Integer> lists = new ArrayDeque<>();
   private int codeDepth;
   private boolean pre;

   private record Inline(HTML.Tag tag, String mark, String suffix, int start, boolean code) {
   }

   private ConditionMarkdown() {
   }

   static String fromHtml(String html) {
      ConditionMarkdown callback = new ConditionMarkdown();

      try {
         new ParserDelegator().parse(new StringReader(html.replace("&apos;", "'")), callback, true);
      } catch (IOException e) {
         throw new UncheckedIOException(e);
      }

      return callback.out.toString().strip();
   }

   static String escape(String text) {
      return text.replace("\\", "\\\\").replace("`", "\\`").replace("*", "\\*").replace("<", "&lt;");
   }

   @Override
   public void handleText(char[] data, int pos) {
      String text = new String(data).replace('\u00A0', ' ');
      this.out.append(this.pre || this.codeDepth > 0 ? text : escape(text));
   }

   @Override
   public void handleStartTag(HTML.Tag tag, MutableAttributeSet attributes, int pos) {
      if (this.pre) {
         return;
      }

      if (tag == HTML.Tag.PRE) {
         this.newLines(2);
         this.out.append("```\n");
         this.pre = true;
      } else if (HEADINGS.containsKey(tag)) {
         this.newLines(2);
         this.out.append(HEADINGS.get(tag));
      } else if (tag == HTML.Tag.UL || tag == HTML.Tag.OL) {
         this.newLines(this.lists.isEmpty() ? 2 : 1);
         this.lists.push(tag == HTML.Tag.OL ? 1 : -1);
      } else if (tag == HTML.Tag.LI) {
         this.newLines(1);
         int number = this.lists.isEmpty() ? -1 : this.lists.pop();
         this.out.append("   ".repeat(this.lists.size())).append(number < 0 ? "- " : number + ". ");
         this.lists.push(number < 0 ? -1 : number + 1);
      } else if (tag == HTML.Tag.P || tag == HTML.Tag.TABLE || tag == HTML.Tag.BLOCKQUOTE) {
         this.paragraph();
      } else if (tag == HTML.Tag.DIV || tag == HTML.Tag.TR) {
         if (!this.atItemStart()) {
            this.newLines(1);
         }
      } else if (tag == HTML.Tag.TD || tag == HTML.Tag.TH) {
         if (!this.out.isEmpty() && this.out.charAt(this.out.length() - 1) != '\n') {
            this.out.append(" | ");
         }
      } else if (tag == HTML.Tag.B || tag == HTML.Tag.STRONG) {
         this.open(tag, "**", "");
      } else if (tag == HTML.Tag.I || tag == HTML.Tag.EM) {
         this.open(tag, "*", "");
      } else if (tag == HTML.Tag.CODE || tag == HTML.Tag.SPAN && isCode(attributes)) {
         this.open(tag, "`", "", true);
         this.codeDepth++;
      } else if (tag == HTML.Tag.SPAN) {
         this.open(tag, "", "");
      } else if (tag == HTML.Tag.A) {
         Object href = attributes.getAttribute(HTML.Attribute.HREF);
         this.open(tag, href == null ? "" : "[", href == null ? "" : "](" + href + ")");
      }
   }

   @Override
   public void handleEndTag(HTML.Tag tag, int pos) {
      if (tag == HTML.Tag.PRE) {
         this.newLines(1);
         this.out.append("```\n\n");
         this.pre = false;
      } else if (!this.pre) {
         if (tag == HTML.Tag.UL || tag == HTML.Tag.OL) {
            this.lists.poll();
            this.newLines(this.lists.isEmpty() ? 2 : 1);
         } else if (HEADINGS.containsKey(tag) || tag == HTML.Tag.P || tag == HTML.Tag.TABLE || tag == HTML.Tag.BLOCKQUOTE) {
            this.paragraph();
         } else if (tag == HTML.Tag.DIV || tag == HTML.Tag.TR || tag == HTML.Tag.LI) {
            this.newLines(1);
         } else if (!this.inlines.isEmpty() && this.inlines.peek().tag() == tag) {
            this.close(this.inlines.pop());
         }
      }
   }

   @Override
   public void handleSimpleTag(HTML.Tag tag, MutableAttributeSet attributes, int pos) {
      if (tag == HTML.Tag.BR) {
         this.out.append(this.pre ? "\n" : "  \n");
      }
   }

   private void open(HTML.Tag tag, String mark, String suffix) {
      this.open(tag, mark, suffix, false);
   }

   private void open(HTML.Tag tag, String mark, String suffix, boolean code) {
      this.inlines.push(new Inline(tag, this.codeDepth > 0 ? "" : mark, this.codeDepth > 0 ? "" : suffix, this.out.length(), code));
   }

   private void close(Inline inline) {
      if (inline.code()) {
         this.codeDepth--;
      }

      if (!inline.mark().isEmpty() && inline.start() <= this.out.length()) {
         String raw = this.out.substring(inline.start());
         String text = raw.strip();
         if (!text.isEmpty()) {
            int from = raw.indexOf(text);
            String closing = inline.suffix().isEmpty() ? inline.mark() : inline.suffix();
            this.out.setLength(inline.start());
            this.out.append(raw, 0, from).append(inline.mark()).append(text).append(closing).append(raw.substring(from + text.length()));
         }
      }
   }

   private static boolean isCode(MutableAttributeSet attributes) {
      Object names = attributes.getAttribute(HTML.Attribute.CLASS);
      return names != null && (" " + names + " ").contains(" code ");
   }

   private void paragraph() {
      if (!this.atItemStart()) {
         this.newLines(this.lists.isEmpty() ? 2 : 1);
      }
   }

   private boolean atItemStart() {
      int line = this.out.lastIndexOf("\n") + 1;
      return !this.lists.isEmpty() && this.out.substring(line).matches(" *(-|\\d+\\.) ");
   }

   private void newLines(int wanted) {
      int present = 0;

      while (present < this.out.length() && this.out.charAt(this.out.length() - 1 - present) == '\n') {
         present++;
      }

      if (present < this.out.length()) {
         this.out.append("\n".repeat(Math.max(0, wanted - present)));
      }
   }
}
