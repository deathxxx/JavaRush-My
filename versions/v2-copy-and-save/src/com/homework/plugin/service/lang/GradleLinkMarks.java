package com.homework.plugin.service.lang;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

public final class GradleLinkMarks {
   public static final long TIMEOUT_MILLIS = TimeUnit.MINUTES.toMillis(60L);
   public static final long UNCONFIRMED_MILLIS = TimeUnit.MINUTES.toMillis(2L);
   public static final long IMPORT_MILLIS = TimeUnit.MINUTES.toMillis(10L);
   private final ConcurrentHashMap<String, Long> deadlines = new ConcurrentHashMap<>();
   private final Set<String> running = ConcurrentHashMap.newKeySet();
   private final Set<String> failed = ConcurrentHashMap.newKeySet();
   private final ConcurrentHashMap<String, Long> importBy = new ConcurrentHashMap<>();
   private final Set<String> started = ConcurrentHashMap.newKeySet();
   private final Set<String> stalled = ConcurrentHashMap.newKeySet();
   private final LongSupplier clockMillis;

   public GradleLinkMarks() {
      this(() -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime()));
   }

   GradleLinkMarks(LongSupplier clockMillis) {
      this.clockMillis = clockMillis;
   }

   public boolean tryMark(String folderPath) {
      if (folderPath == null) {
         return false;
      }

      long now = this.clockMillis.getAsLong();
      boolean[] placed = new boolean[]{false};
      this.deadlines.compute(folderPath, (path, deadline) -> {
         if (deadline != null && this.busy(path, deadline, now)) {
            return (Long)deadline;
         }

         placed[0] = true;
         this.fresh(path);
         return now + TIMEOUT_MILLIS;
      });
      return placed[0];
   }

   public void mark(String folderPath) {
      if (folderPath != null) {
         this.deadlines.compute(folderPath, (path, deadline) -> {
            this.fresh(path);
            return this.clockMillis.getAsLong() + TIMEOUT_MILLIS;
         });
      }
   }

   public void restartUnconfirmed(String folderPath) {
      if (folderPath != null) {
         this.deadlines.compute(folderPath, (path, deadline) -> {
            if (deadline != null && this.confirmed(path)) {
               return (Long)deadline;
            }

            this.fresh(path);
            return this.clockMillis.getAsLong() + TIMEOUT_MILLIS;
         });
      }
   }

   public void confirm(String folderPath) {
      if (folderPath != null) {
         this.deadlines.compute(folderPath, (path, deadline) -> {
            this.failed.remove(path);
            this.stalled.remove(path);
            this.started.add(path);
            this.running.add(path);
            return this.clockMillis.getAsLong() + TIMEOUT_MILLIS;
         });
      }
   }

   public void syncFailed(String folderPath) {
      if (folderPath != null) {
         this.deadlines.compute(folderPath, (path, deadline) -> {
            if (!this.running.contains(path) && this.importBy.remove(path) != null) {
               this.forget(path);
               return null;
            } else {
               this.failed.add(path);
               return (Long)deadline;
            }
         });
      }
   }

   public void syncEnded(String folderPath) {
      if (folderPath != null) {
         this.deadlines.compute(folderPath, (path, deadline) -> {
            if (!this.failed.remove(path) && deadline != null) {
               this.running.remove(path);
               this.importBy.put(path, this.clockMillis.getAsLong() + IMPORT_MILLIS);
               return (Long)deadline;
            } else {
               this.forget(path);
               return null;
            }
         });
      }
   }

   public void importEnded(String folderPath) {
      if (folderPath != null) {
         this.deadlines.compute(folderPath, (path, deadline) -> {
            if (deadline != null && this.importBy.remove(path) != null && this.running.contains(path)) {
               return (Long)deadline;
            }

            this.forget(path);
            return null;
         });
      }
   }

   public void clear(String folderPath) {
      if (folderPath != null) {
         this.deadlines.compute(folderPath, (path, deadline) -> {
            this.forget(path);
            return null;
         });
      }
   }

   public void clearUnconfirmed(String folderPath) {
      if (folderPath != null) {
         this.deadlines.compute(folderPath, (path, deadline) -> {
            if (this.confirmed(path)) {
               return (Long)deadline;
            }

            this.forget(path);
            this.stalled.remove(path);
            return null;
         });
      }
   }

   public Set<String> stalledThisRun() {
      long now = this.clockMillis.getAsLong();
      this.deadlines.forEach((path, deadline) -> {
         if (!this.confirmed(path) && now - (deadline - TIMEOUT_MILLIS) >= UNCONFIRMED_MILLIS) {
            this.stalled.add(path);
         }
      });
      return Collections.unmodifiableSet(new TreeSet<>(this.stalled));
   }

   public boolean lapsed(String folderPath) {
      if (folderPath == null) {
         return false;
      }

      Long deadline = this.deadlines.get(folderPath);
      return deadline != null && !this.busy(folderPath, deadline, this.clockMillis.getAsLong());
   }

   private void fresh(String path) {
      this.forget(path);
      this.stalled.remove(path);
      this.started.add(path);
   }

   private void forget(String path) {
      this.running.remove(path);
      this.failed.remove(path);
      this.importBy.remove(path);
   }

   private boolean confirmed(String path) {
      return this.running.contains(path) || this.importBy.containsKey(path);
   }

   public boolean busy(String folderPath) {
      if (folderPath == null) {
         return false;
      }

      Long deadline = this.deadlines.get(folderPath);
      return deadline != null && this.busy(folderPath, deadline, this.clockMillis.getAsLong());
   }

   public Set<String> busy() {
      long now = this.clockMillis.getAsLong();
      Set<String> live = new TreeSet<>();
      this.deadlines.forEach((path, deadline) -> {
         if (this.busy(path, deadline, now)) {
            live.add(path);
         }
      });
      return Collections.unmodifiableSet(live);
   }

   public Set<String> startedThisRun() {
      return Collections.unmodifiableSet(new TreeSet<>(this.started));
   }

   private boolean busy(String path, long deadline, long now) {
      if (now >= deadline) {
         return false;
      }

      if (this.running.contains(path)) {
         return true;
      }

      Long importDeadline = this.importBy.get(path);
      return importDeadline != null ? now < importDeadline : now - (deadline - TIMEOUT_MILLIS) < UNCONFIRMED_MILLIS;
   }

   public boolean isMarked(String folderPath) {
      if (folderPath == null) {
         return false;
      }

      Long deadline = this.deadlines.get(folderPath);
      if (deadline == null) {
         return false;
      }

      if (this.clockMillis.getAsLong() < deadline) {
         return true;
      }

      this.deadlines.remove(folderPath, deadline);
      return false;
   }

   public long ageMillis(String folderPath) {
      if (folderPath == null) {
         return -1L;
      }

      Long deadline = this.deadlines.get(folderPath);
      long now = this.clockMillis.getAsLong();
      return deadline != null && now < deadline ? now - (deadline - TIMEOUT_MILLIS) : -1L;
   }

   public Set<String> marked() {
      long now = this.clockMillis.getAsLong();
      Set<String> live = new TreeSet<>();
      this.deadlines.forEach((path, deadline) -> {
         if (now < deadline) {
            live.add(path);
         } else {
            this.deadlines.remove(path, deadline);
         }
      });
      return Collections.unmodifiableSet(live);
   }
}
