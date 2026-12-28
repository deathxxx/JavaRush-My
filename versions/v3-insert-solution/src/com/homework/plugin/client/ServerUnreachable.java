package com.homework.plugin.client;

public class ServerUnreachable extends RuntimeException {
   public ServerUnreachable(String message, Throwable cause) {
      super(message, cause);
   }
}
