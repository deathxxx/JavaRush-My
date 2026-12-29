package com.homework.plugin.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jdom.Attribute;
import org.jdom.Content;
import org.jdom.Element;
import org.jdom.Text;

public final class TemplateXml {
   private static final List<String> XML_SUFFIXES = List.of(".xml", ".iml", ".csproj");
   static final String MODULES = "ProjectModuleManager";
   static final String MODULE_ROOTS = "NewModuleRootManager";
   static final String PROJECT_ROOTS = "ProjectRootManager";
   static final String GRADLE = "GradleSettings";
   private static final String LANGUAGE_LEVEL = "languageLevel";
   private static final Pattern PREVIEW_LEVEL = Pattern.compile("JDK_(\\d+)_PREVIEW");
   private static final Pattern LEVEL = Pattern.compile("JDK_(\\d+)(_PREVIEW)?");
   static final String OLD_TEMPLATE_LEVEL = "JDK_13";
   static final String OLD_GRADLE_JVM = "openjdk-24";
   private static final String BOM = "\ufeff";

   private TemplateXml() {
   }

   public static byte[] repaired(String path, byte[] template, byte[] current) {
      if (!isXml(path)) {
         return template;
      }

      Element wanted = parse(new String(template, StandardCharsets.UTF_8));
      if (wanted == null) {
         return template;
      }

      String text = new String(current, StandardCharsets.UTF_8);
      Element root = parse(text);
      if (root == null || !root.getName().equals(wanted.getName()) || hasText(root)) {
         return template;
      }

      if (complete(root, wanted) && !CourseVcsSettings.hasNamespaces(root)) {
         String separator = text.contains("\r\n") ? "\r\n" : "\n";
         String merged = CourseVcsSettings.serialize(root, separator);
         if (text.startsWith("\ufeff")) {
            merged = "\ufeff" + merged;
         }

         if (text.endsWith("\n")) {
            merged = merged + separator;
         }

         return merged.getBytes(StandardCharsets.UTF_8);
      } else {
         return current;
      }
   }

   static boolean isXml(String path) {
      String name = path == null ? "" : path.toLowerCase(Locale.ROOT);
      return XML_SUFFIXES.stream().anyMatch(name::endsWith);
   }

   private static Element parse(String text) {
      return CourseVcsSettings.parse(text.startsWith("\ufeff") ? text.substring(1) : text);
   }

   private static boolean hasText(Element root) {
      for (Content content : root.getContent()) {
         if (content instanceof Text text && !text.getText().isBlank()) {
            return true;
         }
      }

      return false;
   }

   static boolean complete(Element root, Element wanted) {
      boolean changed = false;

      for (Element component : children(wanted, "component")) {
         Element present = find(root, component);
         if (present == null) {
            insertComponent(root, component.clone());
            changed = true;
         } else if ("ProjectModuleManager".equals(component.getAttributeValue("name"))) {
            changed |= completeModules(present, component);
         } else if ("NewModuleRootManager".equals(component.getAttributeValue("name"))) {
            changed |= completeModuleRoots(present, component);
         } else if ("ProjectRootManager".equals(component.getAttributeValue("name"))) {
            changed |= completeLanguageLevel(present, component);
         } else if ("GradleSettings".equals(component.getAttributeValue("name"))) {
            changed |= dropOldGradleJvm(present);
         }
      }

      return changed;
   }

   private static boolean completeLanguageLevel(Element present, Element wanted) {
      Attribute have = present.getAttribute("languageLevel");
      String want = wanted.getAttributeValue("languageLevel");
      if (have != null && replacesLanguageLevel(have.getValue(), want)) {
         have.setValue(want);
         return true;
      } else {
         return false;
      }
   }

   static boolean replacesLanguageLevel(String have, String want) {
      if (have != null && want != null) {
         Matcher template = LEVEL.matcher(want);
         if (!template.matches()) {
            return false;
         }

         Matcher preview = PREVIEW_LEVEL.matcher(have);
         return preview.matches() ? !preview.group(1).equals(template.group(1)) : "JDK_13".equals(have) && !have.equals("JDK_" + template.group(1));
      } else {
         return false;
      }
   }

   private static boolean dropOldGradleJvm(Element gradle) {
      boolean changed = false;

      for (Element linked : children(gradle, "option")) {
         for (Element project : children(linked, "GradleProjectSettings")) {
            for (Element option : children(project, "option")) {
               if ("gradleJvm".equals(option.getAttributeValue("name")) && "openjdk-24".equals(option.getAttributeValue("value"))) {
                  project.removeContent(option);
                  changed = true;
               }
            }
         }
      }

      return changed;
   }

   private static boolean completeModules(Element present, Element wanted) {
      boolean changed = false;

      for (Element list : children(wanted, "modules")) {
         Element have = find(present, list);
         if (have == null) {
            present.addContent(list.clone());
            changed = true;
         } else {
            for (Element module : children(list, "module")) {
               if (find(have, module) == null) {
                  have.addContent(module.clone());
                  changed = true;
               }
            }
         }
      }

      return changed;
   }

   private static boolean completeModuleRoots(Element present, Element wanted) {
      boolean changed = false;
      Element anchor = null;

      for (Element child : children(wanted, null)) {
         Element have = find(present, child);
         if (have == null && isSdkEntry(child)) {
            Element own = sdkEntry(present);
            if (own != null) {
               anchor = own;
               continue;
            }
         }

         if (have == null) {
            Element added = child.clone();
            insertAfter(present, anchor, added);
            anchor = added;
            changed = true;
         } else {
            if ("content".equals(child.getName())) {
               changed |= completeContent(have, child);
            }

            anchor = have;
         }
      }

      return changed;
   }

   private static boolean completeContent(Element present, Element wanted) {
      boolean changed = false;

      for (Element folder : children(wanted, null)) {
         if (find(present, folder) == null) {
            Element added = folder.clone();
            Element firstExclude = children(present, "excludeFolder").stream().findFirst().orElse(null);
            if ("sourceFolder".equals(folder.getName()) && firstExclude != null) {
               present.addContent(present.indexOf(firstExclude), added);
            } else {
               present.addContent(added);
            }

            changed = true;
         }

         if ("sourceFolder".equals(folder.getName())) {
            for (Element exclude : children(present, "excludeFolder")) {
               if (Objects.equals(exclude.getAttributeValue("url"), folder.getAttributeValue("url"))) {
                  present.removeContent(exclude);
                  changed = true;
               }
            }
         }
      }

      return changed;
   }

   private static boolean isSdkEntry(Element element) {
      String type = element.getAttributeValue("type");
      return "orderEntry".equals(element.getName()) && ("jdk".equals(type) || "inheritedJdk".equals(type));
   }

   private static Element sdkEntry(Element parent) {
      for (Element child : children(parent, "orderEntry")) {
         if (isSdkEntry(child)) {
            return child;
         }
      }

      return null;
   }

   static String identity(Element element) {
      for (String attribute : List.of("name", "url", "filepath", "type")) {
         String value = element.getAttributeValue(attribute);
         if (value != null) {
            String key = "filepath".equals(attribute) ? value.replace('\\', '/').toLowerCase(Locale.ROOT) : value;
            return element.getName() + "|" + attribute + "=" + key;
         }
      }

      return element.getName();
   }

   private static Element find(Element parent, Element like) {
      String wanted = identity(like);

      for (Element child : children(parent, like.getName())) {
         if (identity(child).equals(wanted)) {
            return child;
         }
      }

      return null;
   }

   private static void insertComponent(Element root, Element component) {
      String name = Objects.toString(component.getAttributeValue("name"), "");

      for (Element other : children(root, "component")) {
         if (Objects.toString(other.getAttributeValue("name"), "").compareTo(name) > 0) {
            root.addContent(root.indexOf(other), component);
            return;
         }
      }

      root.addContent(component);
   }

   private static void insertAfter(Element parent, Element anchor, Element element) {
      int index = anchor == null ? firstElementIndex(parent) : parent.indexOf(anchor) + 1;
      parent.addContent(index, element);
   }

   private static int firstElementIndex(Element parent) {
      List<Content> content = parent.getContent();

      for (int i = 0; i < content.size(); i++) {
         if (content.get(i) instanceof Element) {
            return i;
         }
      }

      return content.size();
   }

   private static List<Element> children(Element parent, String tag) {
      List<Element> found = new ArrayList<>();

      for (Content content : parent.getContent()) {
         if (content instanceof Element element && (tag == null || tag.equals(element.getName()))) {
            found.add(element);
         }
      }

      return found;
   }
}
