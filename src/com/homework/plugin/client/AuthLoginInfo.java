package com.homework.plugin.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
class AuthLoginInfo {
   public String secretKey;
}
