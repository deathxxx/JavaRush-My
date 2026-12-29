package com.homework.plugin.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.homework.plugin.client.dto.user.MeProfile;
import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.log.PluginLog;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.user.settings.UserSettings;
import com.homework.plugin.util.StudentId;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.RoamingType;
import com.intellij.openapi.components.Storage;
import com.intellij.openapi.util.NullUtils;
import java.io.IOException;
import java.net.HttpCookie;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@com.intellij.openapi.components.State(name = "mainProperties", storages = @Storage(value = "HiTechProperties.xml", roamingType = RoamingType.DISABLED))
public class PropertiesPersistenceService implements PersistentStateComponent<PropertiesPersistenceService.State> {
   private PropertiesPersistenceService.State state = new PropertiesPersistenceService.State();
   private final ObjectMapper objectMapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
   private static final ObjectReader PROFILE_READER = new ObjectMapper()
      .readerFor(MeProfile.class)
      .with(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
      .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

   @Nullable
   public PropertiesPersistenceService.State getState() {
      return this.state;
   }

   public void loadState(@NotNull PropertiesPersistenceService.State state) {
      this.state = state;
   }

   public String getExpansionState() {
      return this.state.expansionPaths;
   }

   public void setExpansionState(String expansionState) {
      this.state.expansionPaths = expansionState;
      this.state.expansionState = null;
   }

   public String getUserId() {
      return StudentId.normalize(this.state.userId);
   }

   public void setUserId(String userId) {
      this.state.userId = userId;
   }

   public String getUserDisplayName() {
      return this.state.userDisplayName;
   }

   public void setUserDisplayName(String userDisplayName) {
      this.state.userDisplayName = userDisplayName;
   }

   public void setMeProfile(MeProfile meProfile) {
      if (NullUtils.notNull(new Object[]{meProfile})) {
         try {
            this.state.userMeProfile = this.objectMapper.writeValueAsString(meProfile);
         } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
         }
      }
   }

   public void clearMeProfile() {
      this.state.userMeProfile = null;
   }

   public MeProfile getMeProfile() {
      return readMeProfile(this.state.userMeProfile);
   }

   static MeProfile readMeProfile(String json) {
      if (Objects.isNull(json)) {
         return null;
      }

      try {
         return (MeProfile)PROFILE_READER.readValue(json);
      } catch (JsonProcessingException e) {
         return null;
      }
   }

   public ProfessionInfo getProfessionOrUnknown() {
      MeProfile profile = this.getMeProfile();
      return !Objects.isNull(profile) && !Objects.isNull(profile.profession) ? profile.profession : ProfessionInfo.UNKNOWN;
   }

   public String getLastVisualizationMode() {
      return this.state.lastVisualizationMode;
   }

   public void setLastVisualizationMode(String lastVisualizationMode) {
      this.state.lastVisualizationMode = lastVisualizationMode;
   }

   public String getSecretKey() {
      return this.state.secretKey;
   }

   public void setSecretKey(String secretKey) {
      this.state.secretKey = secretKey;
   }

   public UserSettings getUserSettings() {
      if (Objects.isNull(this.state.userSettings)) {
         UserSettings userSettings = new UserSettings();
         this.setUserSettings(userSettings);
         return userSettings;
      }

      try {
         return (UserSettings)this.objectMapper.readValue(this.state.userSettings, UserSettings.class);
      } catch (JsonProcessingException e) {
         return new UserSettings();
      }
   }

   public void setUserSettings(UserSettings userSettings) {
      if (NullUtils.notNull(new Object[]{userSettings})) {
         try {
            this.state.userSettings = this.objectMapper.writeValueAsString(userSettings);
         } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
         }
      }
   }

   public Set<String> getBigTaskDownloaded() {
      if (Objects.isNull(this.state.bigTaskDownloaded)) {
         Set<String> bigTaskDownloadedSet = new HashSet<>();
         this.setBigTaskDownloaded(bigTaskDownloadedSet);
         return bigTaskDownloadedSet;
      }

      try {
         TypeReference<HashSet<String>> typeRef = new TypeReference<HashSet<String>>() {};
         return (Set<String>)this.objectMapper.readValue(this.state.bigTaskDownloaded, typeRef);
      } catch (JsonProcessingException e) {
         return new HashSet<>();
      }
   }

   public void setBigTaskDownloaded(Set<String> bigTaskDownloadedSet) {
      if (NullUtils.notNull(new Object[]{bigTaskDownloadedSet})) {
         try {
            this.state.bigTaskDownloaded = this.objectMapper.writeValueAsString(bigTaskDownloadedSet);
         } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
         }
      }
   }

   public HttpCookie getPluginJSessionIdCookie() {
      try {
         if (Objects.isNull(this.state.pluginJSessionIdCookie)) {
            return null;
         }

         PropertiesPersistenceService.CookieStub cookieStub = (PropertiesPersistenceService.CookieStub)this.objectMapper
            .readValue(this.state.pluginJSessionIdCookie, PropertiesPersistenceService.CookieStub.class);
         return this.cookieStubToHttpCookie(cookieStub);
      } catch (IOException e) {
         PluginLog.severe("Cannot read the saved session cookie", e);
         return null;
      }
   }

   public void setPluginJSessionIdCookie(HttpCookie pluginJSessionIdCookie) {
      try {
         if (Objects.isNull(pluginJSessionIdCookie)) {
            this.state.pluginJSessionIdCookie = null;
         } else {
            this.state.pluginJSessionIdCookie = this.objectMapper.writeValueAsString(pluginJSessionIdCookie);
         }
      } catch (JsonProcessingException e) {
         PluginLog.severe("Cannot save the session cookie", e);
      }
   }

   public String getPluginJSessionIdCookieURIHost() {
      return this.state.pluginJSessionIdCookieURIHost;
   }

   public void setPluginJSessionIdCookieURIHost(String pluginJSessionIdCookieURIHost) {
      this.state.pluginJSessionIdCookieURIHost = pluginJSessionIdCookieURIHost;
   }

   public List<TaskTree.Filter> getTaskFilters() {
      if (this.state.taskFilters == null) {
         return null;
      }

      try {
         return (List<TaskTree.Filter>)this.objectMapper.readValue(this.state.taskFilters, new TypeReference<List<TaskTree.Filter>>() {});
      } catch (JsonProcessingException e) {
         PluginLog.warning("Cannot read saved task filters", e);
         return null;
      }
   }

   public void setTaskFilters(List<TaskTree.Filter> taskFilters) {
      try {
         this.state.taskFilters = this.objectMapper.writeValueAsString(taskFilters);
      } catch (JsonProcessingException e) {
         PluginLog.warning("Cannot save task filters", e);
      }
   }

   public String getCurrentTaskKey() {
      return this.state.currentTaskKey;
   }

   public void setCurrentTaskKey(String currentTaskKey) {
      this.state.currentTaskKey = currentTaskKey;
   }

   public void setTaskTree(TaskTree taskTree) {
      try {
         this.state.tasksTree = this.objectMapper.writeValueAsString(taskTree);
      } catch (JsonProcessingException e) {
         PluginLog.severe("Cannot save the task tree", e);
      }
   }

   public TaskTree getTaskTree() {
      if (this.state.tasksTree == null) {
         return null;
      }

      try {
         return (TaskTree)this.objectMapper.readValue(this.state.tasksTree, new TypeReference<TaskTree>() {});
      } catch (JsonProcessingException e) {
         PluginLog.severe("Cannot read the saved task tree", e);
         return null;
      }
   }

   private HttpCookie cookieStubToHttpCookie(PropertiesPersistenceService.CookieStub cookieStub) {
      HttpCookie httpCookie = new HttpCookie(cookieStub.name, cookieStub.value);
      httpCookie.setComment(cookieStub.comment);
      httpCookie.setCommentURL(cookieStub.commentURL);
      httpCookie.setDomain(cookieStub.domain);
      httpCookie.setMaxAge(cookieStub.maxAge);
      httpCookie.setPath(cookieStub.path);
      httpCookie.setPortlist(cookieStub.portlist);
      httpCookie.setSecure(cookieStub.secure);
      httpCookie.setHttpOnly(cookieStub.httpOnly);
      httpCookie.setVersion(cookieStub.version);
      httpCookie.setDiscard(cookieStub.discard);
      return httpCookie;
   }

   private static class CookieStub {
      public String name = null;
      public String value = null;
      public String comment = null;
      public String commentURL = null;
      public String domain = null;
      public long maxAge = 0L;
      public String path = null;
      public String portlist = null;
      public boolean secure = false;
      public boolean httpOnly = false;
      public int version = 0;
      public boolean discard = false;
   }

   static class State {
      public String pluginJSessionIdCookie;
      public String pluginJSessionIdCookieURIHost;
      public String taskFilters;
      public String currentTaskKey;
      public String tasksTree;
      public String secretKey;
      public String lastVisualizationMode;
      public String userDisplayName;
      public String userId;
      public String expansionState;
      public String expansionPaths;
      public String userMeProfile;
      public String userSettings;
      public String bigTaskDownloaded;
   }
}
