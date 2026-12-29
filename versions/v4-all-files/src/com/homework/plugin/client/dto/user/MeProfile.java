package com.homework.plugin.client.dto.user;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class MeProfile {
   public Integer id;
   public String key;
   public String pictureUrl;
   public String displayName;
   public String prefferedLanguage;
   public LanguageInfo contentLanguage;
   public Integer level;
   public Integer sublevel;
   public Integer blackMatter;
   public Integer rating;
   public String country;
   public String city;
   public Boolean isMailSet;
   public Boolean isPasswordSet;
   public String email;
   public String phone;
   public MeStatus statusCode;
   public String statusMessage;
   public MePremiumStatus premiumStatus;
   @JsonIgnore
   public String premiumStatusServerName;
   public MeRole roleStatus;
   @JsonIgnore
   public ProfessionInfo profession;
   @JsonIgnore
   public String professionServerName;

   @JsonProperty("profession")
   public void setProfessionFromServer(String raw) {
      this.professionServerName = raw;
      this.profession = ProfessionName.constantOf(raw);
   }

   @JsonProperty("profession")
   public String professionForState() {
      return ProfessionName.asSent(this);
   }

   @JsonProperty("premiumStatus")
   public void setPremiumStatusFromServer(String raw) {
      this.premiumStatusServerName = raw;
      this.premiumStatus = PremiumStatusName.constantOf(raw);
   }

   @JsonProperty("premiumStatus")
   public String premiumStatusForState() {
      return PremiumStatusName.asSent(this);
   }
}
