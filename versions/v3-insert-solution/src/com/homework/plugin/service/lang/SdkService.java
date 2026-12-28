package com.homework.plugin.service.lang;

import com.intellij.openapi.project.Project;

public interface SdkService {
   void setUpSdk(Project var1);

   default void checkGameEngine(Project project) {
   }

   default void beforeCourseSdkRemoved() {
   }

   default void recheckCourseJdk(Project project) {
   }
}
