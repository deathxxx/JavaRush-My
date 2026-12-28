package com.homework.plugin.service;

import com.homework.plugin.northpanel.MainNorthPanelExtension;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class NorthPanelHolder {
   private final List<WeakReference<MainNorthPanelExtension>> panels = new ArrayList<>();

   public synchronized MainNorthPanelExtension getNorthPanel() {
      List<MainNorthPanelExtension> alive = this.getAllNorthPanels();
      return alive.isEmpty() ? null : alive.get(alive.size() - 1);
   }

   public synchronized void setNorthPanel(MainNorthPanelExtension northPanel) {
      if (northPanel != null) {
         this.sweep();

         for (WeakReference<MainNorthPanelExtension> reference : this.panels) {
            if (reference.get() == northPanel) {
               return;
            }
         }

         this.panels.add(new WeakReference<>(northPanel));
      }
   }

   public synchronized List<MainNorthPanelExtension> getAllNorthPanels() {
      this.sweep();
      List<MainNorthPanelExtension> alive = new ArrayList<>(this.panels.size());

      for (WeakReference<MainNorthPanelExtension> reference : this.panels) {
         MainNorthPanelExtension panel = reference.get();
         if (panel != null) {
            alive.add(panel);
         }
      }

      return Collections.unmodifiableList(alive);
   }

   private void sweep() {
      this.panels.removeIf(reference -> reference.get() == null);
   }
}
