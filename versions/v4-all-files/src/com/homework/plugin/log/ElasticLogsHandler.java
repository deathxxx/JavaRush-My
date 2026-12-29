package com.homework.plugin.log;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.homework.plugin.client.PluginHttpClient;
import com.homework.plugin.util.PluginUnload;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.ToIntFunction;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

public class ElasticLogsHandler extends Handler {
   private static final int QUEUE_LIMIT = 500;
   private static final int BATCH_LIMIT = 50;
   private static final int SEND_INTERVAL_SECONDS = 5;
   private final ObjectMapper objectMapper = new ObjectMapper();
   private final LogQueue<LogRecord> queue = new LogQueue<>(500);
   private final LogSender state = new LogSender();
   private final ScheduledExecutorService sender;
   private final ElasticLogsHandler.Envelope envelope;
   private final ToIntFunction<String> transport;
   private final LongSupplier clock;

   static int sendThroughClient(String payload) {
      return PluginHttpClient.getInstance().sendLogs(payload);
   }

   public ElasticLogsHandler() {
      this(null, ElasticLogsHandler::sendThroughClient, System::currentTimeMillis, true);
   }

   ElasticLogsHandler(ElasticLogsHandler.Envelope envelope, ToIntFunction<String> transport, LongSupplier clock, boolean scheduled) {
      this.objectMapper.setSerializationInclusion(Include.NON_NULL);
      this.objectMapper.setSerializationInclusion(Include.NON_EMPTY);
      this.objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
      this.envelope = envelope != null ? envelope : this::envelopeOf;
      this.transport = transport;
      this.clock = clock;
      if (scheduled) {
         this.sender = PluginUnload.track(Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "JavaRush plugin logs sender");
            thread.setDaemon(true);
            return thread;
         }));
         this.sender.scheduleWithFixedDelay(this::sendPending, 5L, 5L, TimeUnit.SECONDS);
      } else {
         this.sender = null;
      }
   }

   @Override
   public void publish(LogRecord logRecord) {
      if (logRecord != null && LogSendingPolicy.isSentToServer(logRecord.getLevel())) {
         this.queue.offer(logRecord);
      }
   }

   @Override
   public void flush() {
   }

   @Override
   public void close() throws SecurityException {
      if (this.sender != null) {
         this.sender.shutdown();
      }
   }

   void sendPending() {
      try {
         if (!this.state.maySend(this.clock.getAsLong())) {
            return;
         }

         int dropped = this.queue.takeDropped();
         if (dropped > 0) {
            LogRecord lost = new LogRecord(Level.WARNING, dropped + " log records dropped: queue is full");
            if (this.send(this.envelope.of(lost))) {
               return;
            }
         }

         for (LogRecord record : this.queue.drain(50)) {
            if (this.send(this.envelope.of(record))) {
               return;
            }
         }
      } catch (Throwable var5) {
      }
   }

   private String envelopeOf(LogRecord logRecord) throws JsonProcessingException {
      ElasticEnvelop elasticEnvelop = new ElasticEnvelop();
      elasticEnvelop.userInfo = UserInfo.getUserInfo();
      elasticEnvelop.logMessage = new LogMessage(logRecord);
      return this.objectMapper.writeValueAsString(elasticEnvelop);
   }

   private boolean send(String payload) {
      if (payload == null) {
         return false;
      }

      int status = this.transport.applyAsInt(payload);
      LogSender.Outcome outcome = LogSender.outcomeOf(status);
      return this.state.record(outcome, this.clock.getAsLong());
   }

   interface Envelope {
      String of(LogRecord var1) throws JsonProcessingException;
   }
}
