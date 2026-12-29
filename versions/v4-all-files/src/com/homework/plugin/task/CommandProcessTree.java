package com.homework.plugin.task;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

public final class CommandProcessTree<P> {
   private final CommandProcessTree.Processes<P> processes;
   private final AtomicReference<List<P>> remembered = new AtomicReference<>(List.of());
   private static final CommandProcessTree.Processes<ProcessHandle> SYSTEM = new CommandProcessTree.Processes<ProcessHandle>() {
      public boolean isAlive(ProcessHandle process) {
         try {
            return process.isAlive();
         } catch (RuntimeException failure) {
            return false;
         }
      }

      public List<ProcessHandle> descendants(ProcessHandle process) {
         try {
            return process.descendants().toList();
         } catch (RuntimeException failure) {
            return List.of();
         }
      }

      public void kill(ProcessHandle process) {
         process.destroyForcibly();
      }
   };

   public CommandProcessTree(CommandProcessTree.Processes<P> processes) {
      this.processes = processes;
   }

   public static CommandProcessTree<ProcessHandle> system() {
      return new CommandProcessTree<>(SYSTEM);
   }

   public void rememberBeforeSoftStop(P root) {
      this.remembered.set(List.copyOf(this.descendantsOfLiving(root)));
   }

   public List<P> toKill(P root) {
      Set<P> all = new LinkedHashSet<>(this.descendantsOfLiving(root));

      for (P process : this.remembered.get()) {
         all.add(process);
         all.addAll(this.descendantsOfLiving(process));
      }

      return List.copyOf(all);
   }

   public List<P> survivors() {
      Set<P> all = new LinkedHashSet<>();

      for (P process : this.remembered.get()) {
         if (this.processes.isAlive(process)) {
            all.add(process);
            all.addAll(this.processes.descendants(process));
         }
      }

      return List.copyOf(all);
   }

   private List<P> descendantsOfLiving(P process) {
      return process != null && this.processes.isAlive(process) ? this.processes.descendants(process) : List.of();
   }

   public void kill(List<P> victims) {
      for (P process : victims) {
         try {
            this.processes.kill(process);
         } catch (RuntimeException var5) {
         }
      }
   }

   public static ProcessHandle handleOf(Process process) {
      if (process == null) {
         return null;
      }

      try {
         return process.toHandle();
      } catch (UnsupportedOperationException noHandle) {
         try {
            return ProcessHandle.of(process.pid()).orElse(null);
         } catch (RuntimeException noPid) {
            return null;
         }
      } catch (RuntimeException failure) {
         return null;
      }
   }

   public interface Processes<P> {
      boolean isAlive(P var1);

      List<P> descendants(P var1);

      void kill(P var1);
   }
}
