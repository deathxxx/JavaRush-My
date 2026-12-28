package com.homework.plugin.task;

import com.homework.plugin.client.dto.TaskInfo;
import com.homework.plugin.client.dto.user.ProfessionInfo;
import com.homework.plugin.service.PluginPlatform;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class GamesSection {
   static final Set<ProfessionInfo> COURSES = Collections.unmodifiableSet(EnumSet.of(ProfessionInfo.JAVA, ProfessionInfo.JAVA_25));

   private GamesSection() {
   }

   public static boolean isNeeded(PluginPlatform platform, ProfessionInfo profession) {
      return platform == PluginPlatform.INTELLIJ && profession != null && COURSES.contains(profession);
   }

   public static int mergeInto(TaskTree tree, List<TaskInfo> games) {
      if (tree != null && games != null && !games.isEmpty()) {
         if (tree.getQuestList() == null) {
            tree.setQuestList(new ArrayList<>());
         }

         boolean alreadyLoaded = tree.getQuestList()
            .stream()
            .anyMatch(quest -> quest != null && quest.getIdentifier() == Quest.QuestIdentifier.QUEST_GAMES && hasTasks(quest));
         if (alreadyLoaded) {
            return 0;
         }

         tree.getQuestList().removeIf(quest -> quest != null && quest.getIdentifier() == Quest.QuestIdentifier.QUEST_GAMES);
         tree.getQuestList().addAll(new TaskTree(games).getQuestList());
         tree.forgetIndex();
         return games.size();
      } else {
         return 0;
      }
   }

   private static boolean hasTasks(Quest quest) {
      for (Level level : TreeNodeVisibility.levelsOf(quest)) {
         if (!TreeNodeVisibility.tasksOf(level).isEmpty()) {
            return true;
         }
      }

      return false;
   }
}
