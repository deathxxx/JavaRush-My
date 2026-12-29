package com.homework.plugin.service.shared;

public final class SharedDirectory {
   public static final String PROPERTY = "shared.dir";

   private SharedDirectory() {
   }

   public static String nameFrom(String property) {
      if (property == null) {
         return null;
      } else {
         String trimmed = property.trim();
         if (trimmed.isEmpty()) {
            return null;
         } else if (trimmed.indexOf(47) >= 0 || trimmed.indexOf(92) >= 0) {
            return null;
         } else {
            return !trimmed.equals(".") && !trimmed.equals("..") ? trimmed : null;
         }
      }
   }

   public static boolean isUsable(String property) {
      return nameFrom(property) != null;
   }

   public static String fallbackFor(String product) {
      String brand = product == null ? null : product.trim();
      return brand != null && !brand.isEmpty() ? nameFrom("." + brand) : null;
   }
}
