package com.homework.plugin.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TaskErrorResult {
   public JarErrorCode code;
   public String message;
   public String recommendation;
   public String developerMessage;
   public String moreInfoUrl;
   public PremiumRequired premiumRequired;
   public TaskErrorResult.SizeLimit sizeLimit;
   public TaskErrorResult.InvalidPath invalidPath;
   public List<String> onlyResources;

   @JsonIgnoreProperties(ignoreUnknown = true)
   public static class InvalidPath {
      public String path;
      public String reason;
   }

   @JsonIgnoreProperties(ignoreUnknown = true)
   public static class SizeLimit {
      public String path;
      public Long size;
      public Long limit;
   }
}
