package com.homework.plugin.service;

import com.intellij.execution.application.ApplicationConfiguration;
import com.intellij.execution.application.ApplicationConfigurationType;
import com.intellij.execution.configurations.ConfigurationFactory;
import com.intellij.execution.configurations.RunProfileWithCompileBeforeLaunchOption;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

public final class JavaRunConfiguration extends ApplicationConfiguration implements RunProfileWithCompileBeforeLaunchOption {
   public JavaRunConfiguration(String name, @NotNull Project project, @NotNull ApplicationConfigurationType configurationType) {
      super(name, project, configurationType);
   }

   public JavaRunConfiguration(String name, @NotNull Project project) {
      super(name, project);
   }

   public JavaRunConfiguration(String name, @NotNull Project project, @NotNull ConfigurationFactory factory) {
      super(name, project, factory);
   }
}
