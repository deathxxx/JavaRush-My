package com.homework.plugin.service;

import com.intellij.openapi.util.JDOMUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.jdom.Attribute;
import org.jdom.CDATA;
import org.jdom.Content;
import org.jdom.Element;
import org.jdom.Text;

public final class CourseVcsSettings {
   public static final String FILE_NAME = "vcs.xml";
   static final String SETTINGS_COMPONENT = "VcsProjectSettings";
   static final String DETECT_OPTION = "detectVcsMappingsAutomatically";
   static final String MAPPINGS_COMPONENT = "VcsDirectoryMappings";
   public static final String FRESH = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<project version=\"4\">\n  <component name=\"VcsProjectSettings\">\n    <option name=\"detectVcsMappingsAutomatically\" value=\"false\" />\n  </component>\n</project>";
   private static final String PROJECT_DIR = "$PROJECT_DIR$";
   private static final String USER_HOME = "$USER_HOME$";
   private static final Pattern TASK_SEGMENT = Pattern.compile("(?i)(level|task)\\d+");
   private static final Pattern DRIVE = Pattern.compile("^[A-Za-z]:");
   static final String MARK_ONCE = "1";
   static final String MARK_DONE = "2";
   private static final Pattern DOCTYPE = Pattern.compile("<!DOCTYPE");
   private static final Pattern FOREIGN_ENTITY = Pattern.compile("&(?!(?:amp|lt|gt|quot|apos|#[0-9]+|#x[0-9A-Fa-f]+);)");

   private CourseVcsSettings() {
   }

   public static CourseVcsSettings.Step stepFor(String mark) {
      if (mark == null) {
         return CourseVcsSettings.Step.FULL;
      } else {
         return "1".equals(mark) ? CourseVcsSettings.Step.ROOTS_ONLY : CourseVcsSettings.Step.NONE;
      }
   }

   public static String markAfter(CourseVcsSettings.Step step) {
      return step == CourseVcsSettings.Step.FULL ? "1" : "2";
   }

   public static CourseVcsSettings.Step stepBeforeOpen(boolean openedBefore) {
      return openedBefore ? CourseVcsSettings.Step.NONE : CourseVcsSettings.Step.FULL;
   }

   public static CourseVcsSettings.Outcome outcome(CourseVcsSettings.Fix fix) {
      if (fix == null) {
         return CourseVcsSettings.Outcome.RETRY;
      } else {
         return fix.changed() ? CourseVcsSettings.Outcome.WRITE : CourseVcsSettings.Outcome.DONE;
      }
   }

   public static CourseVcsSettings.Fix fix(String current, Predicate<String> isTaskRoot, CourseVcsSettings.Step step) {
      if (step == CourseVcsSettings.Step.NONE) {
         return new CourseVcsSettings.Fix(current, false, 0);
      }

      if (current != null && !current.isBlank()) {
         String body = current.startsWith("\ufeff") ? current.substring(1) : current;
         Element project = parse(body);
         if (project != null && "project".equals(project.getName()) && !hasNamespaces(project)) {
            int removed = 0;

            for (Element component : components(project, "VcsDirectoryMappings")) {
               for (Element mapping : children(component, "mapping")) {
                  String directory = mapping.getAttributeValue("directory");
                  if (directory != null && isTaskRoot.test(directory)) {
                     component.removeContent(mapping);
                     removed++;
                  }
               }
            }

            boolean turnOff = step == CourseVcsSettings.Step.FULL && !detectionOff(project);
            if (turnOff) {
               turnDetectionOff(project);
            }

            if (!turnOff && removed == 0) {
               return new CourseVcsSettings.Fix(current, false, 0);
            }

            String lineSeparator = current.contains("\r\n") ? "\r\n" : "\n";
            return new CourseVcsSettings.Fix(serialize(project, lineSeparator), turnOff, removed);
         } else {
            return null;
         }
      } else {
         return step == CourseVcsSettings.Step.FULL
            ? new CourseVcsSettings.Fix(
               "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<project version=\"4\">\n  <component name=\"VcsProjectSettings\">\n    <option name=\"detectVcsMappingsAutomatically\" value=\"false\" />\n  </component>\n</project>",
               true,
               0
            )
            : new CourseVcsSettings.Fix(current, false, 0);
      }
   }

   public static Predicate<String> taskRootsOf(String vcsXmlPath, String userHome) {
      return taskRootsOf(vcsXmlPath, userHome, (root, folder) -> false);
   }

   public static Predicate<String> taskRootsOf(String vcsXmlPath, String userHome, BiPredicate<String, String> keep) {
      String vcsXml = normalize(vcsXmlPath);
      String settingsDir = vcsXml == null ? null : parent(vcsXml);
      String store = settingsDir == null ? null : parent(settingsDir);
      if (store == null) {
         return directory -> false;
      }

      String root = courseRootOf(store);
      List<String> projectDirs = store.equals(root) ? List.of(store) : List.of(store, root);
      return directory -> isTaskRoot(directory, projectDirs, root, userHome, keep);
   }

   public static String courseRootOf(String storeOrBasePath) {
      String store = normalize(storeOrBasePath);
      if (store == null) {
         return null;
      } else {
         String up = parent(store);
         if (up != null && name(store).startsWith(".idea.") && ".idea".equals(name(up))) {
            String root = parent(up);
            return root == null ? store : root;
         } else {
            return store;
         }
      }
   }

   static boolean isTaskRoot(String directory, List<String> projectDirs, String courseRoot, String userHome) {
      return isTaskRoot(directory, projectDirs, courseRoot, userHome, (root, folder) -> false);
   }

   static boolean isTaskRoot(String directory, List<String> projectDirs, String courseRoot, String userHome, BiPredicate<String, String> keep) {
      if (directory != null && !directory.isBlank() && courseRoot != null) {
         String path = directory.replace('\\', '/');
         List<String> candidates = new ArrayList<>();
         if (path.startsWith("$PROJECT_DIR$")) {
            for (String base : projectDirs) {
               candidates.add(base + path.substring("$PROJECT_DIR$".length()));
            }
         } else if (path.startsWith("$USER_HOME$")) {
            if (userHome == null) {
               return false;
            }

            candidates.add(userHome + path.substring("$USER_HOME$".length()));
         } else {
            if (path.startsWith("$")) {
               return false;
            }

            candidates.add(path);
         }

         String root = normalize(courseRoot);
         if (root == null) {
            return false;
         }

         String src = root + "/src";
         boolean taskRoot = false;

         for (String candidate : candidates) {
            String normalized = normalize(candidate);
            if (normalized != null && insideTaskFolder(normalized, src)) {
               if (keep.test(root, normalized)) {
                  return false;
               }

               taskRoot = true;
            }
         }

         return taskRoot;
      } else {
         return false;
      }
   }

   private static boolean insideTaskFolder(String path, String src) {
      String prefix = src.toLowerCase(Locale.ROOT) + "/";
      if (!path.toLowerCase(Locale.ROOT).startsWith(prefix)) {
         return false;
      }

      for (String segment : path.substring(prefix.length()).split("/")) {
         if (TASK_SEGMENT.matcher(segment).matches()) {
            return true;
         }
      }

      return false;
   }

   static String normalize(String path) {
      if (path != null && !path.isBlank()) {
         String p = path.replace('\\', '/');
         String prefix;
         if (p.startsWith("//")) {
            prefix = "//";
         } else if (p.startsWith("/")) {
            prefix = "/";
         } else if (DRIVE.matcher(p).find()) {
            prefix = p.substring(0, 2) + "/";
            p = p.substring(2);
         } else {
            prefix = "";
         }

         List<String> segments = new ArrayList<>();

         for (String segment : p.split("/")) {
            if (!segment.isEmpty() && !segment.equals(".")) {
               if (segment.equals("..")) {
                  if (segments.isEmpty()) {
                     return null;
                  }

                  segments.remove(segments.size() - 1);
               } else {
                  segments.add(segment);
               }
            }
         }

         return prefix + String.join("/", segments);
      } else {
         return null;
      }
   }

   private static String parent(String normalized) {
      int slash = normalized.lastIndexOf(47);
      if (slash < 0) {
         return null;
      }

      String parent = normalized.substring(0, slash);
      return !parent.isEmpty() && !parent.endsWith(":") && !parent.equals("/") ? parent : null;
   }

   private static String name(String normalized) {
      return normalized.substring(normalized.lastIndexOf(47) + 1);
   }

   private static boolean detectionOff(Element project) {
      List<Element> settings = components(project, "VcsProjectSettings");
      if (settings.isEmpty()) {
         return false;
      }

      for (Element option : children(settings.get(0), "option")) {
         if ("detectVcsMappingsAutomatically".equals(option.getAttributeValue("name"))) {
            String value = option.getAttributeValue("value");
            return value != null && "false".equalsIgnoreCase(value.trim());
         }
      }

      return false;
   }

   private static void turnDetectionOff(Element project) {
      List<Element> settings = components(project, "VcsProjectSettings");
      Element component;
      if (settings.isEmpty()) {
         component = new Element("component").setAttribute("name", "VcsProjectSettings");
         Element before = null;

         for (Element other : children(project, "component")) {
            if (nameOf(other).compareTo("VcsProjectSettings") > 0) {
               before = other;
               break;
            }
         }

         if (before == null) {
            project.addContent(component);
         } else {
            project.addContent(project.indexOf(before), component);
         }
      } else {
         component = settings.get(0);
      }

      for (Element option : children(component, "option")) {
         if ("detectVcsMappingsAutomatically".equals(option.getAttributeValue("name"))) {
            option.setAttribute("value", "false");
            return;
         }
      }

      component.addContent(new Element("option").setAttribute("name", "detectVcsMappingsAutomatically").setAttribute("value", "false"));
   }

   private static String nameOf(Element element) {
      String name = element.getAttributeValue("name");
      return name == null ? "" : name;
   }

   private static List<Element> components(Element project, String name) {
      List<Element> found = new ArrayList<>();

      for (Element component : children(project, "component")) {
         if (name.equals(component.getAttributeValue("name"))) {
            found.add(component);
         }
      }

      return found;
   }

   private static List<Element> children(Element parent, String tag) {
      List<Element> found = new ArrayList<>();

      for (Content content : parent.getContent()) {
         if (content instanceof Element element && tag.equals(element.getName())) {
            found.add(element);
         }
      }

      return found;
   }

   static Element parse(String text) {
      if (!DOCTYPE.matcher(text).find() && !FOREIGN_ENTITY.matcher(text).find()) {
         try {
            return JDOMUtil.load(text);
         } catch (Exception e) {
            return null;
         }
      } else {
         return null;
      }
   }

   static boolean hasNamespaces(Element element) {
      if (element.getNamespaceURI().isEmpty() && element.getAdditionalNamespaces().isEmpty()) {
         for (Attribute attribute : element.getAttributes()) {
            if (!attribute.getNamespace().getURI().isEmpty()) {
               return true;
            }
         }

         for (Content content : element.getContent()) {
            if (content instanceof Element child && hasNamespaces(child)) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   static String serialize(Element root, String lineSeparator) {
      StringBuilder out = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>").append(lineSeparator);
      writeElement(root, 0, out, lineSeparator);
      return out.toString();
   }

   private static void writeElement(Element element, int depth, StringBuilder out, String lineSeparator) {
      String indent = "  ".repeat(depth);
      out.append(indent).append('<').append(element.getQualifiedName());

      for (Attribute attribute : element.getAttributes()) {
         appendAttribute(out, attribute.getQualifiedName(), attribute.getValue());
      }

      List<Content> content = new ArrayList<>();
      boolean onlyText = true;

      for (Content node : element.getContent()) {
         if (!(node instanceof Text text && !(node instanceof CDATA) && text.getText().isBlank()) && (node instanceof Element || node instanceof Text)) {
            content.add(node);
            onlyText &= node instanceof Text;
         }
      }

      if (content.isEmpty()) {
         out.append(" />");
      } else {
         out.append('>');
         if (onlyText) {
            for (Content node : content) {
               appendText(out, (Text)node, false);
            }
         } else {
            String inner = "  ".repeat(depth + 1);

            for (Content node : content) {
               out.append(lineSeparator);
               if (node instanceof Element child) {
                  writeElement(child, depth + 1, out, lineSeparator);
               } else {
                  out.append(inner);
                  appendText(out, (Text)node, true);
               }
            }

            out.append(lineSeparator).append(indent);
         }

         out.append("</").append(element.getQualifiedName()).append('>');
      }
   }

   private static void appendText(StringBuilder out, Text text, boolean strip) {
      String data = strip ? text.getText().strip() : text.getText();
      if (text instanceof CDATA) {
         out.append("<![CDATA[").append(data).append("]]>");
      } else {
         for (int i = 0; i < data.length(); i++) {
            char c = data.charAt(i);
            switch (c) {
               case '&':
                  out.append("&amp;");
                  break;
               case '<':
                  out.append("&lt;");
                  break;
               case '>':
                  out.append("&gt;");
                  break;
               default:
                  out.append(c);
            }
         }
      }
   }

   private static void appendAttribute(StringBuilder out, String name, String value) {
      out.append(' ').append(name).append("=\"");

      for (int i = 0; i < value.length(); i++) {
         char c = value.charAt(i);
         switch (c) {
            case '\t':
               out.append("&#9;");
               break;
            case '\n':
               out.append("&#10;");
               break;
            case '\r':
               out.append("&#13;");
               break;
            case '"':
               out.append("&quot;");
               break;
            case '&':
               out.append("&amp;");
               break;
            case '<':
               out.append("&lt;");
               break;
            case '>':
               out.append("&gt;");
               break;
            default:
               out.append(c);
         }
      }

      out.append('"');
   }

   public record Fix(String text, boolean detectionTurnedOff, int rootsRemoved) {
      public boolean changed() {
         return this.detectionTurnedOff || this.rootsRemoved > 0;
      }
   }

   public enum Outcome {
      RETRY,
      DONE,
      WRITE;
   }

   public enum Step {
      FULL,
      ROOTS_ONLY,
      NONE;
   }
}
