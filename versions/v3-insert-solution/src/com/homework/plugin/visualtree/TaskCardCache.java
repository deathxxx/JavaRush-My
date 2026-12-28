package com.homework.plugin.visualtree;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import javax.swing.JPanel;

public final class TaskCardCache {
   static final int LIMIT = 200;
   private final Map<TaskCardLook, JPanel> cards = new LinkedHashMap<TaskCardLook, JPanel>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<TaskCardLook, JPanel> eldest) {
         return this.size() > 200;
      }
   };

   public JPanel get(TaskCardLook look, Function<TaskCardLook, JPanel> builder) {
      if (look == null) {
         return builder.apply(null);
      }

      JPanel cached = this.cards.get(look);
      if (cached != null) {
         return cached;
      }

      JPanel built = builder.apply(look);
      if (built != null) {
         this.cards.put(look, built);
      }

      return built;
   }

   public void forgetAll() {
      this.cards.clear();
   }

   public int size() {
      return this.cards.size();
   }
}
