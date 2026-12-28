package com.homework.plugin.client;

import com.homework.plugin.client.dto.TaskTemplateInfo;

public final class TaskTemplate {
   private TaskTemplate() {
   }

   public static boolean hasFiles(TaskTemplateInfo template) {
      return template != null && template.files != null && template.files.length > 0;
   }
}
