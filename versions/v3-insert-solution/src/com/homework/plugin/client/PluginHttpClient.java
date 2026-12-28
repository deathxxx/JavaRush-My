package com.homework.plugin.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.homework.plugin.client.dto.CourseQuestInfo;
import com.homework.plugin.client.dto.QuestLevelInfo;
import com.homework.plugin.client.dto.TaskConditionInfo;
import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.client.dto.TaskListInfo;
import com.homework.plugin.client.dto.TaskRunResult;
import com.homework.plugin.client.dto.TaskRunUserSolution;
import com.homework.plugin.client.dto.TaskStatusUpdateInfo;
import com.homework.plugin.client.dto.publishgame.AppManageInfo;
import com.homework.plugin.client.dto.publishgame.ProjectInfo;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.client.dto.v2.TaskRunBodyV2;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.mentor.MentorDetailsFile;
import com.homework.plugin.service.PluginPlatform;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.PluginVersion;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.lang.PluginPlatformService;
import com.homework.plugin.service.shared.PlatformAddress;
import com.homework.plugin.service.shared.PlatformAddressService;
import com.homework.plugin.service.shared.SharedSettingsPublisher;
import com.homework.plugin.task.GamesSection;
import com.homework.plugin.task.Task;
import com.homework.plugin.task.TaskListMapper;
import com.homework.plugin.task.TaskStatus;
import com.homework.plugin.ui.RunTexts;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.util.io.HttpRequests;
import com.intellij.util.net.JdkProxyProvider;
import java.io.IOException;
import java.io.InputStream;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.CookieStore;
import java.net.HttpCookie;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Builder;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.BodyPublishers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PluginHttpClient {
   private volatile HttpClient httpClient;
   private static volatile PluginHttpClient instance;
   private final String baseUrl = ((PlatformAddressService)ApplicationManager.getApplication().getService(PlatformAddressService.class)).baseUrl();
   private final String esCredentials = ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class))
      .getProperty("es.credentials");
   private final Logger LOG = ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger();
   private String userAgent = "plugin:unknown";
   private volatile List<TaskInfo> gamesSectionCache;
   private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10L);
   static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30L);
   static final Duration RUN_TIMEOUT = Duration.ofMinutes(4L);
   public static final int LOG_NOT_DELIVERED = -1;
   private static final ObjectMapper READER = lenientMapper().configure(StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION.mappedFeature(), true);
   private static final ObjectMapper WRITER = new ObjectMapper();

   public void forgetGamesSection() {
      TaskConditionCache.forgetAll();
      this.gamesSectionCache = null;
   }

   private static Authenticator proxyAuthenticator() {
      try {
         return JdkProxyProvider.getInstance().getAuthenticator();
      } catch (Throwable t) {
         return null;
      }
   }

   private PluginHttpClient() {
      CookieHandler previous = CookieHandler.getDefault();
      CookieHandler ours = new CookieManager(new PersistentCookieStore(), CookiePolicy.ACCEPT_ALL);
      CookieHandler.setDefault(ours);
      Authenticator proxyAuth = proxyAuthenticator();
      this.httpClient = buildClient(CookieHandler.getDefault(), proxyAuth);
      PluginUnload.onUnload(() -> PluginHttpClientUnload.restore(ours, previous));
      PluginUnload.onUnload(this.httpClient::shutdownNow);
      PluginUnload.onUnload(PluginHttpClient::forget);
      this.LOG.log(Level.INFO, "HTTP client created: " + this.httpClient);

      try {
         this.userAgent = "plugin:" + PluginVersion.current();
      } catch (Throwable t) {
         this.LOG.log(Level.WARNING, "Cannot read the plugin version from resources", t);
      }
   }

   static HttpClient buildClient(CookieHandler cookies, Authenticator proxyAuth) {
      Builder main = HttpClient.newBuilder()
         .connectTimeout(CONNECT_TIMEOUT)
         .cookieHandler(cookies)
         .followRedirects(Redirect.ALWAYS)
         .executor(HttpWorkers.create());
      if (proxyAuth != null) {
         main = main.authenticator(proxyAuth);
      }

      return main.build();
   }

   private static synchronized void forget() {
      instance.httpClient = PluginHttpClientUnload.closedClient();
   }

   public static synchronized PluginHttpClient getInstance() {
      if (instance == null) {
         instance = new PluginHttpClient();
      }

      return instance;
   }

   public void restoreSession(String jsessionId) {
      if (jsessionId != null && !jsessionId.isBlank()) {
         HttpCookie cookie = new HttpCookie("JSESSIONID", jsessionId);
         cookie.setDomain(PlatformAddress.hostOf(this.baseUrl));
         cookie.setPath("/");
         cookie.setVersion(0);
         cookie.setSecure(this.baseUrl.toLowerCase(Locale.ROOT).startsWith("https://"));
         CookieHandler.getDefault();
         CookieStore store = ((CookieManager)CookieHandler.getDefault()).getCookieStore();
         store.add(URI.create(this.baseUrl), cookie);
      }
   }

   public String latestPublishedVersion(String pluginXmlId, String ideBuild) {
      if (pluginXmlId != null && !pluginXmlId.isBlank() && ideBuild != null && !ideBuild.isBlank()) {
         try {
            String payload = String.format("{\"build\":\"%s\",\"pluginXMLIds\":[\"%s\"]}", ideBuild, pluginXmlId);
            HttpRequest request = HttpRequest.newBuilder()
               .timeout(REQUEST_TIMEOUT)
               .uri(URI.create("https://plugins.jetbrains.com/api/search/compatibleUpdates"))
               .setHeader("Content-Type", "application/json")
               .setHeader("User-Agent", this.userAgent)
               .setHeader("Accept-Encoding", "gzip")
               .POST(BodyPublishers.ofString(payload))
               .build();
            HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
            if (response.statusCode() != 200) {
               this.LOG.log(Level.WARNING, "Marketplace answered " + response.statusCode() + " on update check");
               return null;
            } else {
               JsonNode updates = READER.readTree(response.body());
               return updates.isArray() && !updates.isEmpty() ? updates.get(0).path("version").asText(null) : null;
            }
         } catch (Exception e) {
            this.LOG.log(Level.WARNING, "Cannot ask the marketplace about updates", e);
            return null;
         }
      } else {
         return null;
      }
   }

   public int sendLogs(String log) {
      try {
         return (Integer)HttpRequests.post(this.baseUrl + "/plugin-data", "application/json")
            .connectTimeout((int)CONNECT_TIMEOUT.toMillis())
            .readTimeout((int)REQUEST_TIMEOUT.toMillis())
            .userAgent(this.userAgent)
            .throwStatusCodeException(false)
            .tuner(connection -> connection.setRequestProperty("Authorization", this.esCredentials))
            .connect(request -> {
               request.write(log);
               HttpURLConnection connection = (HttpURLConnection)request.getConnection();
               int status = connection.getResponseCode();
               InputStream body = status < 400 ? connection.getInputStream() : connection.getErrorStream();
               if (body != null) {
                  try (body) {
                     body.readAllBytes();
                  }
               }

               return status;
            });
      } catch (Exception failure) {
         return -1;
      }
   }

   public ProjectInfo getProjectInfo(String taskKey) {
      String url = this.baseUrl + "/api/1.0/rest/projects/project" + taskKey;
      HttpRequest request = HttpRequest.newBuilder()
         .timeout(REQUEST_TIMEOUT)
         .uri(URI.create(url))
         .setHeader("Content-Type", "application/json")
         .setHeader("User-Agent", this.userAgent)
         .setHeader("Accept-Encoding", "gzip")
         .GET()
         .build();

      try {
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         if (response.statusCode() != 200) {
            this.LOG.log(Level.WARNING, "Cannot retrieve project info for " + taskKey + ", response code " + response.statusCode());
            return null;
         } else {
            ObjectMapper objectMapper = READER;
            return (ProjectInfo)objectMapper.readValue(response.body(), ProjectInfo.class);
         }
      } catch (Exception failure) {
         if (failure instanceof InterruptedException) {
            Thread.currentThread().interrupt();
         }

         if (Unreachable.looksLikeConnectionFailure(failure)) {
            this.LOG.log(Level.SEVERE, "Cannot reach the server while retrieving ProjectInfo.", failure);
            throw new ServerUnreachable("ProjectInfo request did not reach the server", failure);
         } else {
            this.LOG.log(Level.SEVERE, "Error while retrieving ProjectInfo.", failure);
            return null;
         }
      }
   }

   public CompletableFuture<MeProfile> getUserInfo() {
      try {
         PluginHttpClient.Reader<MeProfile> objectMapper = new PluginHttpClient.Reader<>(MeProfile.class);
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(this.baseUrl + "/api/1.0/rest/me"))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", this.userAgent)
            .setHeader("Accept-Encoding", "gzip")
            .GET()
            .build();
         return this.httpClient
            .sendAsync(request, HttpCompression.stringBody())
            .thenApply(response -> this.profileOrNull(response.statusCode(), response.body(), objectMapper));
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while retrieving userInfo", e);
         return CompletableFuture.failedFuture(e);
      }
   }

   private MeProfile profileOrNull(int statusCode, String body, PluginHttpClient.Reader<MeProfile> objectMapper) {
      SessionVerdict verdict = SessionVerdict.of(statusCode, body);
      if (verdict != SessionVerdict.ALIVE) {
         this.LOG
            .log(
               Level.WARNING,
               "MeProfile request looks like a dead session: status " + statusCode + ", body " + (body == null ? "none" : body.length() + " bytes")
            );
         if (verdict == SessionVerdict.DEAD) {
            ((SharedSettingsPublisher)ApplicationManager.getApplication().getService(SharedSettingsPublisher.class)).forgetSession();
         }

         return null;
      } else {
         try {
            return objectMapper.readValue(body);
         } catch (Exception e) {
            this.LOG.log(Level.SEVERE, "Error while parsing userInfo", e);
            return null;
         }
      }
   }

   public MeProfile getUserInfoSync() {
      try {
         PluginHttpClient.Reader<MeProfile> objectMapper = new PluginHttpClient.Reader<>(MeProfile.class);
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(this.baseUrl + "/api/1.0/rest/me"))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", this.userAgent)
            .setHeader("Accept-Encoding", "gzip")
            .GET()
            .build();
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         return this.profileOrNull(response.statusCode(), response.body(), objectMapper);
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while retrieving userInfo", e);
         return null;
      }
   }

   public CompletableFuture<OptionalInt> getUnreadMessagesCount() {
      return this.requestUnreadCount("/api/1.0/rest/dialogues/unread/count", "messages");
   }

   public CompletableFuture<OptionalInt> getUnreadNotificationsCount() {
      return this.requestUnreadCount("/api/1.0/rest/notifications/unread/count", "notifications");
   }

   private CompletableFuture<OptionalInt> requestUnreadCount(String path, String what) {
      try {
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(this.baseUrl + path))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", this.userAgent)
            .setHeader("Accept-Encoding", "gzip")
            .GET()
            .build();
         return this.httpClient
            .sendAsync(request, HttpCompression.stringBody())
            .thenApply(response -> UnreadCount.parse(response.statusCode(), response.body()));
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while requesting unread " + what + " count", e);
         return CompletableFuture.completedFuture(OptionalInt.empty());
      }
   }

   public boolean loginWithSecretKey(String secretKey) {
      return this.loginBySecretKey(secretKey).succeeded();
   }

   public LoginOutcome loginBySecretKey(String secretKey) {
      try {
         AuthLoginInfo authLoginInfo = new AuthLoginInfo();
         authLoginInfo.secretKey = secretKey;
         String requestBody = WRITER.writeValueAsString(authLoginInfo);
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(this.baseUrl + "/api/1.0/rest/auth/login/secret"))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", this.userAgent)
            .setHeader("Accept-Encoding", "gzip")
            .POST(BodyPublishers.ofString(requestBody))
            .build();
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         if (response.statusCode() == 200) {
            this.LOG.log(Level.INFO, "Login completed");
            return LoginOutcome.SUCCESS;
         } else {
            this.LOG.log(Level.WARNING, "Login with secret key failed.\nResponse code : " + response.statusCode() + "\nResponse: " + response.body());
            return LoginOutcome.REJECTED;
         }
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while login", e);
         if (e instanceof InterruptedException) {
            Thread.currentThread().interrupt();
         }

         return Unreachable.looksLikeConnectionFailure(e) ? LoginOutcome.UNREACHABLE : LoginOutcome.REJECTED;
      }
   }

   public List<TaskStatusUpdateInfo> getTaskStatuses(String taskKey) {
      return this.requestTaskStatuses("?contentTaskKey=" + taskKey, "quest of " + taskKey);
   }

   public List<TaskStatusUpdateInfo> getAllTaskStatuses() {
      return this.requestTaskStatuses("", "whole course");
   }

   public List<CourseQuestInfo> getCourseQuests() {
      return this.requestList(this.baseUrl + "/api/1.0/rest/quests", "course quests", new TypeReference<List<CourseQuestInfo>>() {});
   }

   public List<QuestLevelInfo> getQuestLevels(String questKey) {
      return this.requestList(
         this.baseUrl + "/api/1.0/rest/quests/quest" + questKey + "/levels", "levels of " + questKey, new TypeReference<List<QuestLevelInfo>>() {}
      );
   }

   public List<TaskInfo> getLevelTasks(String questKey, int level) {
      String url = this.baseUrl
         + "/api/1.0/rest/tasks?filter=ALL&profile=PLUGIN&quest="
         + URLEncoder.encode(questKey, StandardCharsets.UTF_8)
         + "&level="
         + level
         + "&offset=0&limit=100";
      List<TaskListInfo> page = this.requestList(url, "tasks of " + questKey + " level " + level, new TypeReference<List<TaskListInfo>>() {});
      return page == null ? null : TaskListMapper.toTaskInfoList(page);
   }

   public List<TaskInfo> getLevelTasksAcrossQuests(int level) {
      String url = this.baseUrl + "/api/1.0/rest/tasks?filter=ALL&profile=PLUGIN&level=" + level + "&offset=0&limit=100";
      List<TaskListInfo> page = this.requestList(url, "tasks of level " + level + " (any quest)", new TypeReference<List<TaskListInfo>>() {});
      return page == null ? null : TaskListMapper.toTaskInfoList(page);
   }

   public TaskByKeyAnswer getTaskByKey(String taskKey) {
      String url = this.baseUrl + "/api/1.0/rest/tasks/task" + URLEncoder.encode(taskKey, StandardCharsets.UTF_8);
      HttpRequest request = HttpRequest.newBuilder()
         .timeout(REQUEST_TIMEOUT)
         .uri(URI.create(url))
         .setHeader("Content-Type", "application/json")
         .setHeader("User-Agent", this.userAgent)
         .setHeader("Accept-Encoding", "gzip")
         .GET()
         .build();

      try {
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         if (response.statusCode() != 200) {
            this.LOG.log(Level.INFO, "Task " + taskKey + " by key: response code " + response.statusCode());
            return TaskByKeyAnswer.of(response.statusCode(), null);
         } else {
            return TaskByKeyAnswer.of(200, (TaskListInfo)READER.readValue(response.body(), TaskListInfo.class));
         }
      } catch (Exception e) {
         if (e instanceof InterruptedException) {
            Thread.currentThread().interrupt();
         }

         this.LOG
            .log(
               Level.INFO,
               "Task " + taskKey + " by key: no answer (" + (Unreachable.looksLikeConnectionFailure(e) ? "connection failure" : "unreadable body") + "): " + e
            );
         return TaskByKeyAnswer.noAnswer();
      }
   }

   private <T> List<T> requestList(String url, String what, TypeReference<List<T>> type) {
      HttpRequest request = HttpRequest.newBuilder()
         .timeout(REQUEST_TIMEOUT)
         .uri(URI.create(url))
         .setHeader("Content-Type", "application/json")
         .setHeader("User-Agent", this.userAgent)
         .setHeader("Accept-Encoding", "gzip")
         .GET()
         .build();

      try {
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         if (response.statusCode() != 200) {
            this.LOG.log(Level.WARNING, "Cannot retrieve " + what + ", response code " + response.statusCode());
            return null;
         } else {
            ObjectMapper objectMapper = READER;
            return (List<T>)objectMapper.readValue(response.body(), type);
         }
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while retrieving " + what + ".", e);
         return null;
      }
   }

   private List<TaskStatusUpdateInfo> requestTaskStatuses(String query, String what) {
      List<TaskStatusUpdateInfo> result = new ArrayList<>();
      String url = this.baseUrl + "/api/1.0/rest/plugin/tasks/statuses" + query;
      HttpRequest request = HttpRequest.newBuilder()
         .timeout(REQUEST_TIMEOUT)
         .uri(URI.create(url))
         .setHeader("Content-Type", "application/json")
         .setHeader("User-Agent", this.userAgent)
         .setHeader("Accept-Encoding", "gzip")
         .GET()
         .build();

      try {
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         if (response.statusCode() != 200) {
            this.LOG.log(Level.WARNING, "Cannot retrieve task statuses (" + what + "), response code " + response.statusCode());
            return null;
         } else {
            ObjectMapper objectMapper = READER;
            result.addAll(
               (Collection<? extends TaskStatusUpdateInfo>)objectMapper.readValue(
                  response.body(), new TypeReference<Collection<? extends TaskStatusUpdateInfo>>() {}
               )
            );
            return result;
         }
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while retrieving task statuses (" + what + ").", e);
         return null;
      }
   }

   public List<TaskInfo> getTaskMap() {
      List<TaskInfo> result = new ArrayList<>();
      String url = this.baseUrl + "/api/1.0/rest/plugin/tasks";
      HttpRequest request = HttpRequest.newBuilder()
         .timeout(REQUEST_TIMEOUT)
         .uri(URI.create(url))
         .setHeader("Content-Type", "application/json")
         .setHeader("User-Agent", this.userAgent)
         .setHeader("Accept-Encoding", "gzip")
         .GET()
         .build();

      try {
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         if (response.statusCode() != 200) {
            this.LOG.log(Level.WARNING, "Cannot retrieve task map, response code " + response.statusCode());
            return null;
         }

         ObjectMapper objectMapper = READER;
         result.addAll((Collection<? extends TaskInfo>)objectMapper.readValue(response.body(), new TypeReference<Collection<? extends TaskInfo>>() {}));
         if (this.isGamesSectionNeeded()) {
            try {
               List<TaskInfo> games = this.getGamesMap();
               if (games != null) {
                  result.addAll(games);
               }
            } catch (Exception gamesFailed) {
               this.LOG.log(Level.WARNING, "Games section did not arrive; the course is shown without it", gamesFailed);
            }
         }

         return result;
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while retrieving task map.", e);
         return null;
      }
   }

   public boolean isGamesSectionNeeded() {
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      MeProfile meProfile = settings.getMeProfile();
      PluginPlatform platform = ((PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class))
         .getService(PluginPlatformService.class)
         .getPluginPlatform();
      return GamesSection.isNeeded(platform, meProfile == null ? null : meProfile.profession);
   }

   public List<TaskInfo> getGamesMap() {
      List<TaskInfo> cached = this.gamesSectionCache;
      if (cached != null) {
         return new ArrayList<>(cached);
      }

      String url = this.baseUrl + "/api/1.0/rest/plugin/tasks?questIdentifier=QUEST_GAMES";
      HttpRequest request = HttpRequest.newBuilder()
         .timeout(REQUEST_TIMEOUT)
         .uri(URI.create(url))
         .setHeader("Content-Type", "application/json")
         .setHeader("User-Agent", this.userAgent)
         .setHeader("Accept-Encoding", "gzip")
         .GET()
         .build();

      try {
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         if (response.statusCode() != 200) {
            this.LOG.log(Level.WARNING, "Cannot retrieve games section, response code " + response.statusCode());
            return null;
         }

         ObjectMapper objectMapper = READER;
         List<TaskInfo> games = (List<TaskInfo>)objectMapper.readValue(response.body(), new TypeReference<List<TaskInfo>>() {});
         if (games != null && !games.isEmpty()) {
            this.gamesSectionCache = games;
         }

         return games;
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while retrieving task map.", e);
         return null;
      }
   }

   public CompletableFuture<TaskConditionInfo> getTaskCondition(String taskKey) {
      TaskConditionInfo cached = TaskConditionCache.get(taskKey);
      if (cached != null) {
         this.LOG.log(Level.INFO, "Task condition for " + taskKey + " taken from the cache");
         return CompletableFuture.completedFuture(cached);
      }

      try {
         PluginHttpClient.Reader<TaskConditionInfo> objectMapper = new PluginHttpClient.Reader<>(TaskConditionInfo.class);
         String url = String.format(this.baseUrl + "/api/1.0/rest/tasks/task%s/details", taskKey);
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(url))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", "PLUGIN_4")
            .setHeader("Accept-Encoding", "gzip")
            .GET()
            .build();
         return this.httpClient
            .sendAsync(request, HttpCompression.stringBody())
            .thenApply(
               response -> {
                  if (response.statusCode() != 200) {
                     this.LOG.log(Level.INFO, "Task condition for " + taskKey + ": response code " + response.statusCode());
                  }

                  TaskConditionInfo condition = objectMapper.readValue(response.body());
                  MentorDetailsFile.record(
                     taskKey,
                     response.statusCode(),
                     response.body(),
                     condition != null
                        && TaskContent.hasAnyContent(
                           condition.condition, condition.conditionHtml, condition.requirements == null ? 0 : condition.requirements.length
                        ),
                     condition != null && condition.premiumRequired != null,
                     this.LOG
                  );
                  return condition;
               }
            )
            .thenApply(
               condition -> {
                  if (!TaskContent.hasAnyContent(
                     condition.condition, condition.conditionHtml, condition.requirements == null ? 0 : condition.requirements.length
                  )) {
                     this.LOG
                        .log(
                           Level.WARNING,
                           "Task condition for "
                              + taskKey
                              + " arrived empty"
                              + (condition.premiumRequired != null ? " (the task is locked by subscription)" : " — the session may be dead")
                        );
                  }

                  TaskConditionCache.remember(taskKey, condition);
                  return (TaskConditionInfo)condition;
               }
            );
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while retrieving task condition for task " + taskKey, e);
         return null;
      }
   }

   public CompletableFuture<FilesAnswer> getTaskFiles(String taskKey, boolean askV2) {
      try {
         String url = FileProtocol.withVersion(String.format(this.baseUrl + "/api/1.0/rest/tasks/task%s/files", taskKey), askV2);
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(url))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", "PLUGIN_4")
            .setHeader("Accept-Encoding", "gzip")
            .GET()
            .build();
         return this.httpClient
            .sendAsync(request, HttpCompression.stringBody())
            .thenApply(response -> parseFilesAnswer(response.statusCode(), response.body()));
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while retrieving task files for task " + taskKey, e);
         return null;
      }
   }

   public CompletableFuture<TaskRunResult> run(Task task, TaskRunUserSolution solution, RunResultHandler.AnswerListener answers) {
      try {
         RunResultHandler handler = new RunResultHandler(task, null, List.of(), answers);
         String url = String.format(this.baseUrl + "/api/1.0/rest/tasks/task%s/run", task.getKey());
         String requestBody = runBodyV1(solution);
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(RUN_TIMEOUT)
            .uri(URI.create(url))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", this.userAgent)
            .setHeader("Accept-Encoding", "gzip")
            .POST(BodyPublishers.ofString(requestBody))
            .build();
         return this.httpClient.sendAsync(request, HttpCompression.stringBody()).thenApply(handler::handle);
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while running task " + task.getKey(), e);
         return null;
      }
   }

   public CompletableFuture<FilesAnswer> getCorrectSolution(String taskKey, boolean askV2) {
      try {
         String url = FileProtocol.withVersion(String.format(this.baseUrl + "/api/1.0/rest/tasks/task%s/solution", taskKey), askV2);
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(url))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", "PLUGIN_4")
            .setHeader("Accept-Encoding", "gzip")
            .GET()
            .build();
         return this.httpClient
            .sendAsync(request, HttpCompression.stringBody())
            .thenApply(response -> parseFilesAnswer(response.statusCode(), response.body()));
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while retrieving correct solution for task " + taskKey, e);
         return null;
      }
   }

   public TaskStatus taskStatusOrNull(String taskKey) {
      try {
         PluginHttpClient.Reader<TaskConditionInfo> objectMapper = new PluginHttpClient.Reader<>(TaskConditionInfo.class);
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(String.format(this.baseUrl + "/api/1.0/rest/tasks/task%s/details", taskKey)))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", this.userAgent)
            .setHeader("Accept-Encoding", "gzip")
            .GET()
            .build();
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         if (response.statusCode() != 200) {
            this.LOG.log(Level.WARNING, "Cannot read the status of task " + taskKey + ", response code " + response.statusCode());
            return null;
         }

         TaskConditionInfo info = objectMapper.readValue(response.body());
         if (info != null && info.userStatus != null) {
            try {
               return TaskStatus.valueOf(info.userStatus.name());
            } catch (IllegalArgumentException unknown) {
               this.LOG.log(Level.WARNING, "Unknown task status from the server: " + info.userStatus.name());
               return null;
            }
         } else {
            return null;
         }
      } catch (Exception e) {
         this.LOG.log(Level.WARNING, "Error while reading the status of task " + taskKey, e);
         return null;
      }
   }

   public boolean resetTask(String taskKey) {
      String url = String.format(this.baseUrl + "/api/1.0/rest/tasks/task%s/reset", taskKey);
      HttpRequest request = HttpRequest.newBuilder()
         .timeout(REQUEST_TIMEOUT)
         .uri(URI.create(url))
         .setHeader("Content-Type", "application/json")
         .setHeader("User-Agent", "PLUGIN_4")
         .setHeader("Accept-Encoding", "gzip")
         .GET()
         .build();

      try {
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         return response.statusCode() == 200;
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while task reset " + taskKey, e);
         return false;
      }
   }

   public void logout() {
      try {
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(this.baseUrl + "/logout"))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", this.userAgent)
            .setHeader("Accept-Encoding", "gzip")
            .GET()
            .build();
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         if (response.statusCode() != 200) {
            this.LOG.log(Level.WARNING, "Logout response : " + response.statusCode() + "\nResponse : " + response.body());
         }
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while logout.", e);
      }
   }

   public boolean publish(AppManageInfo appManageInfo) {
      try {
         String url = this.baseUrl + "/api/1.0/rest/apps";
         String requestBody = null;

         try {
            requestBody = WRITER.writeValueAsString(appManageInfo);
         } catch (JsonProcessingException e) {
            this.LOG.log(Level.SEVERE, "Error writing AppManageInfo as String", e);
         }

         HttpRequest request = HttpRequest.newBuilder()
            .timeout(REQUEST_TIMEOUT)
            .uri(URI.create(url))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", this.userAgent)
            .setHeader("Accept-Encoding", "gzip")
            .POST(BodyPublishers.ofString(Objects.requireNonNull(requestBody)))
            .build();
         HttpResponse<String> response = this.httpClient.send(request, HttpCompression.stringBody());
         return response.statusCode() == 200;
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while publishing game on the server", e);
         return false;
      }
   }

   public static ObjectMapper lenientMapper() {
      ObjectMapper mapper = new ObjectMapper();
      mapper.configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true);
      mapper.configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE, true);
      mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
      return mapper;
   }

   static String runBodyV1(TaskRunUserSolution solution) throws JsonProcessingException {
      return WRITER.writeValueAsString(solution);
   }

   static String runBodyV2(TaskRunBodyV2 body) throws JsonProcessingException {
      return WRITER.writeValueAsString(body);
   }

   public CompletableFuture<TaskRunResult> runV2(
      Task task, TaskRunBodyV2 body, RunResultHandler.VersionListener versionListener, List<RunTexts.Sent> largest, RunResultHandler.AnswerListener answers
   ) {
      try {
         RunResultHandler handler = new RunResultHandler(task, versionListener, largest, answers);
         String url = FileProtocol.withVersion(String.format(this.baseUrl + "/api/1.0/rest/tasks/task%s/run", task.getKey()), true);
         String requestBody = runBodyV2(body);
         HttpRequest request = HttpRequest.newBuilder()
            .timeout(RUN_TIMEOUT)
            .uri(URI.create(url))
            .setHeader("Content-Type", "application/json")
            .setHeader("User-Agent", this.userAgent)
            .setHeader("Accept-Encoding", "gzip")
            .POST(BodyPublishers.ofString(requestBody))
            .build();
         return this.httpClient.sendAsync(request, HttpCompression.stringBody()).thenApply(handler::handle);
      } catch (Exception e) {
         this.LOG.log(Level.SEVERE, "Error while running task " + task.getKey() + " (file protocol v2)", e);
         return null;
      }
   }

   static FilesAnswer parseFilesAnswer(int status, String body) {
      return FilesAnswer.parse(status, body, READER);
   }

   private static final class Reader<T> {
      private final Class<T> type;

      Reader(Class<T> type) {
         this.type = type;
      }

      T readValue(String content) {
         try {
            return (T)PluginHttpClient.READER.readValue(content, this.type);
         } catch (IOException ioe) {
            throw new CompletionException(ioe);
         }
      }
   }
}
