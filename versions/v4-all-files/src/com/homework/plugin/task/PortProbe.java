package com.homework.plugin.task;

import java.io.IOException;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.UnknownHostException;

public final class PortProbe {
   static final int CONNECT_TIMEOUT_MS = 500;

   private PortProbe() {
   }

   public static boolean busy(int port) {
      return busy(port, PortProbe.Binder.SOCKETS, PortProbe.Listener.SOCKETS);
   }

   static boolean busy(int port, PortProbe.Binder binder, PortProbe.Listener listener) {
      for (String loopback : new String[]{"127.0.0.1", "::1"}) {
         InetAddress address;
         try {
            address = InetAddress.getByName(loopback);
         } catch (UnknownHostException | SecurityException noAddress) {
            continue;
         }

         try {
            binder.bind(address, port);
         } catch (BindException taken) {
            if (assignable(address, binder) && listener.accepts(address, port)) {
               return true;
            }
         } catch (IOException | SecurityException var10) {
         }
      }

      return false;
   }

   private static boolean assignable(InetAddress address, PortProbe.Binder binder) {
      try {
         binder.bind(address, 0);
         return true;
      } catch (IOException | SecurityException unavailable) {
         return false;
      }
   }

   @FunctionalInterface
   interface Binder {
      PortProbe.Binder SOCKETS = (address, port) -> {
         try (ServerSocket socket = new ServerSocket()) {
            socket.setReuseAddress(false);
            socket.bind(new InetSocketAddress(address, port));
         }
      };

      void bind(InetAddress var1, int var2) throws IOException;
   }

   @FunctionalInterface
   interface Listener {
      PortProbe.Listener SOCKETS = (address, port) -> {
         try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(address, port), 500);
            return true;
         } catch (IOException | SecurityException refused) {
            return false;
         }
      };

      boolean accepts(InetAddress var1, int var2);
   }
}
