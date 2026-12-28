package com.homework.plugin.service.shared;

import com.fasterxml.jackson.databind.JsonNode;

public record SchemaVersion(int major, int minor) implements Comparable<SchemaVersion> {
   public static final SchemaVersion CURRENT = new SchemaVersion(1, 0);

   public static SchemaVersion parse(JsonNode node) {
      if (node == null || node.isNull()) {
         return null;
      }

      if (node.isNumber()) {
         return new SchemaVersion(node.intValue(), 0);
      }

      if (!node.isTextual()) {
         return null;
      }

      String text = node.textValue().trim();
      int dot = text.indexOf(46);

      try {
         if (dot < 0) {
            return new SchemaVersion(Integer.parseInt(text), 0);
         }

         int major = Integer.parseInt(text.substring(0, dot));
         int minor = Integer.parseInt(text.substring(dot + 1));
         return new SchemaVersion(major, minor);
      } catch (NumberFormatException e) {
         return null;
      }
   }

   public int compareTo(SchemaVersion other) {
      return this.major != other.major ? Integer.compare(this.major, other.major) : Integer.compare(this.minor, other.minor);
   }

   public boolean isMajorAheadOf(SchemaVersion ours) {
      return this.major > ours.major;
   }

   public String canonical() {
      return this.major + "." + this.minor;
   }
}
