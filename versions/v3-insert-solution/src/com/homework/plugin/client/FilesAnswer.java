package com.homework.plugin.client;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.homework.plugin.client.dto.TaskTemplateInfo;
import com.homework.plugin.client.dto.v2.TaskFilesV2;
import java.io.IOException;
import java.util.concurrent.CompletionException;

public sealed interface FilesAnswer permits FilesAnswer.Refused, FilesAnswer.V1, FilesAnswer.V2, FilesAnswer.Broken {
   String VERSION_FIELD = "fileProtocolVersion";

   static FilesAnswer parse(int status, String body, ObjectMapper reader) {
      if (status >= 200 && status <= 299) {
         JsonNode version = versionField(body, reader);
         if (!version.isMissingNode() && !version.isNull()) {
            if (version.isIntegralNumber() && version.asLong() == 2L) {
               TaskFilesV2 answer;
               try {
                  answer = (TaskFilesV2)reader.readValue(body, TaskFilesV2.class);
               } catch (JsonProcessingException unreadable) {
                  return new FilesAnswer.Broken("v2 answer is unreadable: " + unreadable.getOriginalMessage());
               }

               return answer != null && answer.files != null ? new FilesAnswer.V2(answer) : new FilesAnswer.Broken("v2 answer without the files array");
            } else {
               return new FilesAnswer.Broken("fileProtocolVersion=" + version);
            }
         } else {
            try {
               return new FilesAnswer.V1((TaskTemplateInfo)reader.readValue(body, TaskTemplateInfo.class));
            } catch (IOException notV1) {
               throw new CompletionException(notV1);
            }
         }
      } else {
         return new FilesAnswer.Refused(status, errorCode(body, reader));
      }
   }

   static String describe(FilesAnswer answer) {
      if (answer instanceof FilesAnswer.Refused refused) {
         return "HTTP " + refused.status() + (refused.code() == null ? "" : " " + refused.code());
      } else if (answer instanceof FilesAnswer.V1) {
         return "v1 answer";
      } else if (answer instanceof FilesAnswer.V2 v2) {
         return "v2 answer with " + v2.answer().files.length + " file(s)";
      } else {
         return answer instanceof FilesAnswer.Broken broken ? "broken answer: " + broken.reason() : "no answer";
      }
   }

   private static JsonNode versionField(String body, ObjectMapper reader) {
      try {
         JsonParser parser = reader.getFactory().createParser(body);

         label67: {
            MissingNode var8;
            label68: {
               JsonNode var4;
               try {
                  if (parser.nextToken() != JsonToken.START_OBJECT) {
                     var8 = MissingNode.getInstance();
                     break label68;
                  }

                  while (true) {
                     if (parser.nextToken() != JsonToken.FIELD_NAME) {
                        break label67;
                     }

                     String name = parser.currentName();
                     parser.nextToken();
                     if ("fileProtocolVersion".equals(name)) {
                        var4 = (JsonNode)reader.readTree(parser);
                        break;
                     }

                     parser.skipChildren();
                  }
               } catch (Throwable var6) {
                  if (parser != null) {
                     try {
                        parser.close();
                     } catch (Throwable var5) {
                        var6.addSuppressed(var5);
                     }
                  }

                  throw var6;
               }

               if (parser != null) {
                  parser.close();
               }

               return var4;
            }

            if (parser != null) {
               parser.close();
            }

            return var8;
         }

         if (parser != null) {
            parser.close();
         }
      } catch (IOException | RuntimeException notJson) {
         return MissingNode.getInstance();
      }

      return MissingNode.getInstance();
   }

   private static String errorCode(String body, ObjectMapper reader) {
      try {
         JsonNode code = reader.readTree(body).path("code");
         return code.isTextual() ? code.asText() : null;
      } catch (IOException | RuntimeException notJson) {
         return null;
      }
   }

   record Broken(String reason) implements FilesAnswer {
   }

   record Refused(int status, String code) implements FilesAnswer {
   }

   record V1(TaskTemplateInfo template) implements FilesAnswer {
   }

   record V2(TaskFilesV2 answer) implements FilesAnswer {
   }
}
