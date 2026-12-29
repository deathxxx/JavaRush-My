package com.homework.plugin.visualtree;

import com.homework.plugin.task.Course2026Modules;
import com.homework.plugin.task.CourseStatusIndex;
import com.homework.plugin.task.Level;
import com.homework.plugin.task.LevelToExpand;
import com.homework.plugin.task.NodeIdentity;
import com.homework.plugin.task.Quest;
import com.homework.plugin.task.TaskTree;
import com.homework.plugin.task.TreeNodeVisibility;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class AutoExpansion<P> {
   private P level;
   private boolean reconsidered;
   private boolean openedQuest;

   static boolean mayExpandFirst(int expandedLevels) {
      return expandedLevels == 0;
   }

   void expanded(P chosen) {
      this.expanded(chosen, false);
   }

   void expanded(P chosen, boolean openedItsQuest) {
      this.level = chosen;
      this.openedQuest = openedItsQuest;
   }

   boolean collapsesQuest(boolean sameQuest) {
      return this.openedQuest && !sameQuest;
   }

   P toReplace(P newChoice, AutoExpansion.Knowledge knowledge, int expandedLevels, boolean oursExpanded) {
      if (this.level != null && !this.reconsidered && knowledge == AutoExpansion.Knowledge.CAN_JUDGE) {
         this.reconsidered = true;
         return newChoice != null && !Objects.equals(this.level, newChoice) && this.stillOurs(expandedLevels, oursExpanded) ? this.level : null;
      } else {
         return null;
      }
   }

   boolean stillOurs(int expandedLevels, boolean oursExpanded) {
      return this.level != null && expandedLevels == 1 && oursExpanded;
   }

   P level() {
      return this.level;
   }

   static AutoExpansion.Choice choose(TaskTree tree, CourseStatusIndex index) {
      Course2026Modules.Placement target = Course2026Modules.expansionTarget(tree, index);
      if (target != null && AutoExpansion.Place.distinguishes(tree, target.quest())) {
         return new AutoExpansion.Choice(AutoExpansion.Place.of(target.quest(), target.level()), AutoExpansion.Knowledge.CAN_JUDGE);
      }

      List<Quest> quests = TreeNodeVisibility.questsWithoutGames(tree);
      if (quests.isEmpty()) {
         return new AutoExpansion.Choice(null, AutoExpansion.Knowledge.NOTHING_TO_JUDGE);
      }

      Quest quest = quests.get(0);
      String questPrefix = TreeNodeVisibility.questPrefixOf(quest, tree, index);
      List<Integer> numbers = new ArrayList<>();

      for (Level level : TreeNodeVisibility.levelsOf(quest)) {
         numbers.add(level == null ? null : level.getIdentifier());
      }

      Integer chosen = LevelToExpand.choose(numbers, questPrefix, index);
      return new AutoExpansion.Choice(
         AutoExpansion.Place.of(quest, chosen),
         LevelToExpand.canJudge(questPrefix, index) ? AutoExpansion.Knowledge.CAN_JUDGE : AutoExpansion.Knowledge.NOTHING_TO_JUDGE
      );
   }

   record Choice(AutoExpansion.Place place, AutoExpansion.Knowledge knowledge) {
   }

   enum Knowledge {
      CAN_JUDGE,
      NOTHING_TO_JUDGE;
   }

   record Place(Object quest, Integer level) {
      static AutoExpansion.Place of(Quest quest, Integer level) {
         return quest != null && level != null ? new AutoExpansion.Place(NodeIdentity.ofQuest(quest), level) : null;
      }

      Quest questIn(TaskTree tree) {
         for (Quest quest : TreeNodeVisibility.questsWithoutGames(tree)) {
            if (Objects.equals(NodeIdentity.ofQuest(quest), this.quest)) {
               return quest;
            }
         }

         return null;
      }

      static boolean distinguishes(TaskTree tree, Quest quest) {
         Object identity = NodeIdentity.ofQuest(quest);
         int same = 0;

         for (Quest other : TreeNodeVisibility.questsWithoutGames(tree)) {
            if (Objects.equals(NodeIdentity.ofQuest(other), identity)) {
               same++;
            }
         }

         return same == 1;
      }
   }
}
