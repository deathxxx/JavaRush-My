package com.homework.plugin.client;

public enum LoginOutcome {
   SUCCESS,
   REJECTED,
   UNREACHABLE;

   public boolean succeeded() {
      return this == SUCCESS;
   }
}
