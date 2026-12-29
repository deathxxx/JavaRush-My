package com.homework.plugin.service;

import com.homework.plugin.log.LoggerService;
import com.homework.plugin.service.lang.SdkService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ProjectRootManager;
import java.util.Objects;
import java.util.logging.Logger;

public class PythonSdkService implements SdkService {
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();

   @Override
   public void setUpSdk(Project project) {
      if (!Objects.nonNull(ProjectRootManager.getInstance(project).getProjectSdk())) {
         ;
      }
   }
}
