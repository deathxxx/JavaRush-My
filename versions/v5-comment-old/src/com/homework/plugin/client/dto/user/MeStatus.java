package com.homework.plugin.client.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum MeStatus {
   @JsonProperty("unknown")
   UNKNOWN,
   @JsonProperty("beginner")
   BEGINNER,
   @JsonProperty("active")
   ACTIVE,
   @JsonProperty("strong")
   STRONG,
   @JsonProperty("graduated")
   GRADUATED,
   @JsonProperty("internship_in_progress")
   INTERNSHIP_IN_PROGRESS,
   @JsonProperty("internship_completed")
   INTERNSHIP_COMPLETED,
   @JsonProperty("resume_completed")
   RESUME_COMPLETED,
   @JsonProperty("looking_for_job")
   LOOKING_FOR_JOB,
   @JsonProperty("have_job")
   HAVE_JOB;
}
