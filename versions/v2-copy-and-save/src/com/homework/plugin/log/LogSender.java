package com.homework.plugin.log;

final class LogSender {
   private boolean stopped;
   private int failuresInRow;
   private long silentUntil;

   boolean maySend(long now) {
      return !this.stopped && now >= this.silentUntil;
   }

   boolean isStopped() {
      return this.stopped;
   }

   boolean record(LogSender.Outcome outcome, long now) {
      switch (outcome) {
         case ACCEPTED:
            this.failuresInRow = 0;
            this.silentUntil = 0L;
            return false;
         case REJECTED_FOR_GOOD:
            this.stopped = true;
            return true;
         default:
            this.failuresInRow++;
            long pause = LogSendingPolicy.pauseAfter(this.failuresInRow);
            if (pause > 0L) {
               this.silentUntil = now + pause;
               return true;
            } else {
               return false;
            }
      }
   }

   static LogSender.Outcome outcomeOf(int statusCode) {
      if (LogSendingPolicy.isSuccess(statusCode)) {
         return LogSender.Outcome.ACCEPTED;
      } else {
         return LogSendingPolicy.shouldStopSending(statusCode) ? LogSender.Outcome.REJECTED_FOR_GOOD : LogSender.Outcome.FAILED;
      }
   }

   enum Outcome {
      ACCEPTED,
      REJECTED_FOR_GOOD,
      FAILED;
   }
}
