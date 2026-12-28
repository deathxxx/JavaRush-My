package com.homework.plugin.client;

import com.homework.plugin.log.PluginLog;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.shared.PlatformAddressService;
import com.homework.plugin.service.shared.SharedSettingsPublisher;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import java.io.IOException;
import java.net.CookieStore;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class PersistentCookieStore implements CookieStore {
   private final Map<String, List<HttpCookie>> storage = new ConcurrentHashMap<>();
   private final PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication()
      .getService(PersistentStateComponent.class);
   private final String host = ((PlatformAddressService)ApplicationManager.getApplication().getService(PlatformAddressService.class)).host();
   public static final String LOG_RECEIVER_PATH = "/plugin-data";
   private static final ThreadLocal<Boolean> WITHOUT_COOKIES = ThreadLocal.withInitial(() -> Boolean.FALSE);

   public PersistentCookieStore() {
      HttpCookie pluginJSessionIdCookie = this.settings.getPluginJSessionIdCookie();
      String pluginJSessionIdCookieURIHost = this.settings.getPluginJSessionIdCookieURIHost();
      if (!Objects.isNull(pluginJSessionIdCookie) && !Objects.isNull(pluginJSessionIdCookieURIHost)) {
         if (!SessionCookie.isUsable(pluginJSessionIdCookie.getValue(), pluginJSessionIdCookie.getMaxAge())) {
            PluginLog.warning("Saved session cookie is not usable; it is dropped", null);
            this.settings.setPluginJSessionIdCookie(null);
            this.settings.setPluginJSessionIdCookieURIHost(null);
         } else {
            List<HttpCookie> cookies = new CopyOnWriteArrayList<>();
            cookies.add(pluginJSessionIdCookie);
            this.storage.put(pluginJSessionIdCookieURIHost, cookies);
         }
      }
   }

   @Override
   public void add(URI uri, HttpCookie cookie) {
      if (Objects.isNull(cookie)) {
         throw new NullPointerException("cookie is null");
      }

      if (acceptsFrom(uri)) {
         boolean ourSession = SessionCookieMatcher.isOurs(cookie.getDomain(), uri.getHost(), this.host) && "JSESSIONID".equals(cookie.getName());
         if (ourSession && !SessionCookie.isUsable(cookie.getValue(), cookie.getMaxAge())) {
            this.forgetSession(uri.getHost(), cookie);
         } else {
            List<HttpCookie> httpCookies = this.storage.computeIfAbsent(uri.getHost(), key -> new CopyOnWriteArrayList<>());
            httpCookies.remove(cookie);
            httpCookies.add(cookie);
            if (ourSession) {
               this.settings.setPluginJSessionIdCookie(cookie);
               this.settings.setPluginJSessionIdCookieURIHost(uri.getHost());
               ((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).publishSession(cookie.getValue());
            }
         }
      }
   }

   private void forgetSession(String requestHost, HttpCookie cookie) {
      List<HttpCookie> httpCookies = this.storage.get(requestHost);
      if (!Objects.isNull(httpCookies)) {
         httpCookies.remove(cookie);
      }

      this.settings.setPluginJSessionIdCookie(null);
      this.settings.setPluginJSessionIdCookieURIHost(null);
      ((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).publishSession("");
   }

   @Override
   public List<HttpCookie> get(URI uri) {
      if (uri == null) {
         throw new NullPointerException("uri is null");
      } else {
         return cookiesFor(uri, this.storage.get(uri.getHost()));
      }
   }

   static List<HttpCookie> cookiesFor(URI uri, List<HttpCookie> hostCookies) {
      List<HttpCookie> result = new ArrayList<>();
      if (!isLogReceiver(uri) && !Objects.isNull(hostCookies) && !WITHOUT_COOKIES.get()) {
         dropExpired(hostCookies);
         result.addAll(hostCookies);
         return result;
      } else {
         return result;
      }
   }

   static boolean isLogReceiver(URI uri) {
      String path = uri.normalize().getPath();
      if (path == null) {
         return false;
      }

      String trimmed = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
      return trimmed.endsWith("/plugin-data");
   }

   static boolean acceptsFrom(URI uri) {
      return !Objects.isNull(uri) && !isLogReceiver(uri) && !WITHOUT_COOKIES.get();
   }

   public static <T> T withoutCookies(PersistentCookieStore.IoWork<T> work) throws IOException {
      Boolean before = WITHOUT_COOKIES.get();
      WITHOUT_COOKIES.set(Boolean.TRUE);

      try {
         return work.run();
      } finally {
         WITHOUT_COOKIES.set(before);
      }
   }

   static void dropExpired(List<HttpCookie> cookies) {
      cookies.removeIf(HttpCookie::hasExpired);
   }

   @Override
   public List<HttpCookie> getCookies() {
      List<HttpCookie> result = new ArrayList<>();
      this.storage.forEach((uri, cookieList) -> {
         dropExpired((List<HttpCookie>)cookieList);
         result.addAll((Collection<? extends HttpCookie>)cookieList);
      });
      return result;
   }

   @Override
   public List<URI> getURIs() {
      return this.storage.keySet().stream().map(s -> {
         try {
            return new URI(s);
         } catch (URISyntaxException e) {
            PluginLog.warning("Saved cookie has a broken URI: " + s, e);
            return null;
         }
      }).collect(Collectors.toList());
   }

   @Override
   public boolean remove(URI uri, HttpCookie cookie) {
      if (Objects.isNull(cookie)) {
         throw new NullPointerException("cookie is null");
      }

      if (Objects.isNull(uri)) {
         return false;
      }

      if (SessionCookieMatcher.isOurs(cookie.getDomain(), uri.getHost(), this.host) && "JSESSIONID".equals(cookie.getName())) {
         this.settings.setPluginJSessionIdCookie(null);
         this.settings.setPluginJSessionIdCookieURIHost(null);
      }

      List<HttpCookie> httpCookies = this.storage.get(uri.getHost());
      return httpCookies != null && httpCookies.remove(cookie);
   }

   @Override
   public boolean removeAll() {
      this.storage.clear();
      this.settings.setPluginJSessionIdCookie(null);
      this.settings.setPluginJSessionIdCookieURIHost(null);
      return true;
   }

   @FunctionalInterface
   public interface IoWork<T> {
      T run() throws IOException;
   }
}
