package com.homework.plugin.client.dto.v2;

import com.homework.plugin.client.dto.TaskTemplateInfo;
import java.util.Date;

public class TaskFilesV2 {
   public TaskFileV2[] files;
   public Integer fileProtocolVersion;
   public String inputData;
   public TaskTemplateInfo.ContentTaskExecutionType executionType;
   public TaskTemplateInfo.ContentTaskStyleCheckType styleCheckType;
   public Date updatedTime;
}
