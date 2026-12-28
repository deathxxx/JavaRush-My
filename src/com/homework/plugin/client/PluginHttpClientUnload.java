package com.homework.plugin.client;

import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.PushPromiseHandler;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;

public final class PluginHttpClientUnload {
   private PluginHttpClientUnload() {
   }

   public static HttpClient closedClient() {
      return new PluginHttpClientUnload.Unloaded();
   }

   public static void restore(CookieHandler ours, CookieHandler previous) {
      if (CookieHandler.getDefault() == ours) {
         CookieHandler.setDefault(previous);
      }
   }

   private static final class Unloaded extends HttpClient {
      private static IOException unloaded() {
         return new IOException("the plugin is unloaded");
      }

      @Override
      public <T> HttpResponse<T> send(HttpRequest request, BodyHandler<T> handler) throws IOException {
         throw unloaded();
      }

      @Override
      public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, BodyHandler<T> handler) {
         return CompletableFuture.failedFuture(unloaded());
      }

      @Override
      public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, BodyHandler<T> handler, PushPromiseHandler<T> push) {
         return CompletableFuture.failedFuture(unloaded());
      }

      @Override
      public Optional<CookieHandler> cookieHandler() {
         return Optional.empty();
      }

      @Override
      public Optional<Duration> connectTimeout() {
         return Optional.empty();
      }

      @Override
      public Redirect followRedirects() {
         return Redirect.NEVER;
      }

      @Override
      public Optional<ProxySelector> proxy() {
         return Optional.empty();
      }

      @Override
      public SSLContext sslContext() {
         return null;
      }

      @Override
      public SSLParameters sslParameters() {
         return new SSLParameters();
      }

      @Override
      public Optional<Authenticator> authenticator() {
         return Optional.empty();
      }

      @Override
      public Version version() {
         return Version.HTTP_1_1;
      }

      @Override
      public Optional<Executor> executor() {
         return Optional.empty();
      }

      public boolean isTerminated() {
         return true;
      }
   }
}
