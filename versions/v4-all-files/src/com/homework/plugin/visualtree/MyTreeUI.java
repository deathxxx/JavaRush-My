package com.homework.plugin.visualtree;

import com.homework.plugin.ui.PluginColorUtil;
import com.homework.plugin.ui.PluginImageUtil;
import com.intellij.ui.SimpleColoredComponent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.util.Enumeration;
import javax.swing.CellRendererPane;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JTree;
import javax.swing.plaf.basic.BasicTreeUI;
import javax.swing.plaf.basic.BasicTreeUI.NodeDimensionsHandler;
import javax.swing.tree.TreePath;
import javax.swing.tree.AbstractLayoutCache.NodeDimensions;

public class MyTreeUI extends BasicTreeUI {
   private final Icon expandedIcon = new ImageIcon(PluginImageUtil.getTreeViewExpanded());
   private final Icon collapsedIcon = new ImageIcon(PluginImageUtil.getTreeViewCollapsed());
   private int measuredTreeWidth = -1;
   private final ComponentListener widthWatcher = new ComponentAdapter() {
      @Override
      public void componentResized(ComponentEvent event) {
         if (MyTreeUI.this.tree != null && MyTreeUI.this.tree.getWidth() != MyTreeUI.this.measuredTreeWidth) {
            MyTreeUI.this.measuredTreeWidth = MyTreeUI.this.tree.getWidth();
            if (MyTreeUI.this.treeState != null) {
               MyTreeUI.this.treeState.invalidateSizes();
            }

            MyTreeUI.this.tree.revalidate();
            MyTreeUI.this.tree.repaint();
         }
      }
   };

   @Override
   protected CellRendererPane createCellRendererPane() {
      CellRendererPane cellRendererPane = new CellRendererPane() {
         @Override
         public Component add(Component comp) {
            if (comp instanceof SimpleColoredComponent) {
               this.setBackground(comp.getBackground());
            }

            return super.add(comp);
         }
      };
      cellRendererPane.setLayout(new BorderLayout());
      return cellRendererPane;
   }

   @Override
   protected NodeDimensions createNodeDimensions() {
      return new NodeDimensionsHandler() {
         @Override
         public Rectangle getNodeDimensions(Object value, int row, int depth, boolean expanded, Rectangle size) {
            if (value instanceof TaskTreeNode) {
               Rectangle bounds = size != null ? size : new Rectangle();
               bounds.x = this.getRowX(row, depth);
               bounds.y = 0;
               bounds.width = MyTreeUI.this.cardRowWidth(MyTreeUI.cardX(bounds.x));
               bounds.height = TaskCardBuilder.getCardHeight();
               return bounds;
            } else {
               return super.getNodeDimensions(value, row, depth, expanded, size);
            }
         }
      };
   }

   @Override
   protected void installListeners() {
      super.installListeners();
      this.tree.addComponentListener(this.widthWatcher);
   }

   @Override
   protected void uninstallListeners() {
      this.tree.removeComponentListener(this.widthWatcher);
      super.uninstallListeners();
   }

   @Override
   public void paint(Graphics g, JComponent c) {
      if (this.tree != c) {
         throw new InternalError("incorrect component");
      }

      if (this.treeState != null) {
         Rectangle paintBounds = g.getClipBounds();
         Insets insets = this.tree.getInsets();
         TreePath initialPath = this.getClosestPathForLocation(this.tree, 0, paintBounds.y);
         Enumeration<?> paintingEnumerator = this.treeState.getVisiblePathsFrom(initialPath);
         int row = this.treeState.getRowForPath(initialPath);
         int endY = paintBounds.y + paintBounds.height;
         this.drawingCache.clear();
         if (initialPath != null && paintingEnumerator != null) {
            for (TreePath parentPath = initialPath.getParentPath(); parentPath != null; parentPath = parentPath.getParentPath()) {
               this.paintVerticalPartOfLeg(g, paintBounds, insets, parentPath);
               this.drawingCache.put(parentPath, Boolean.TRUE);
            }

            boolean done = false;
            Rectangle boundsBuffer = new Rectangle();
            boolean rootVisible = this.isRootVisible();

            while (!done && paintingEnumerator.hasMoreElements()) {
               TreePath path = (TreePath)paintingEnumerator.nextElement();
               if (path != null) {
                  boolean isLeaf = this.treeModel.isLeaf(path.getLastPathComponent());
                  boolean isExpanded;
                  boolean hasBeenExpanded;
                  if (isLeaf) {
                     hasBeenExpanded = false;
                     isExpanded = false;
                  } else {
                     isExpanded = this.treeState.getExpandedState(path);
                     hasBeenExpanded = this.tree.hasBeenExpanded(path);
                  }

                  boolean isCard = isCardRow(path.getLastPathComponent());
                  Rectangle bounds = this.getPathBounds(path, insets, boundsBuffer, isCard, paintBounds.width);
                  if (bounds == null) {
                     return;
                  }

                  Object lastPathComponent = path.getLastPathComponent();
                  if (lastPathComponent instanceof LevelTreeNode) {
                     g.setColor(PluginColorUtil.TASK_TREE_LEVEL_NODE);
                     g.fillRect(0, bounds.y, bounds.width, bounds.height);
                     g.setColor(PluginColorUtil.TASK_TREE_BG);
                     g.drawLine(0, bounds.y + bounds.height - 1, bounds.width, bounds.y + bounds.height - 1);
                  } else if (lastPathComponent instanceof QuestTreeNode) {
                     g.setColor(PluginColorUtil.TASK_TREE_QUEST_NODE);
                     g.fillRect(0, bounds.y, bounds.width, bounds.height);
                     g.setColor(PluginColorUtil.TASK_TREE_BG);
                     g.drawLine(0, bounds.y + bounds.height - 1, bounds.width, bounds.y + bounds.height - 1);
                  }

                  TreePath var20 = path.getParentPath();
                  if (var20 != null) {
                     if (this.drawingCache.get(var20) == null) {
                        this.paintVerticalPartOfLeg(g, paintBounds, insets, var20);
                        this.drawingCache.put(var20, Boolean.TRUE);
                     }

                     this.paintHorizontalPartOfLeg(g, paintBounds, insets, bounds, path, row, isExpanded, hasBeenExpanded, isLeaf);
                  } else if (rootVisible && row == 0) {
                     this.paintHorizontalPartOfLeg(g, paintBounds, insets, bounds, path, row, isExpanded, hasBeenExpanded, isLeaf);
                  }

                  if (this.shouldPaintExpandControl(path, row, isExpanded, hasBeenExpanded, isLeaf)) {
                     this.paintExpandControl(g, paintBounds, insets, bounds, path, row, isExpanded, hasBeenExpanded, isLeaf);
                  }

                  this.paintRow(g, paintBounds, insets, bounds, path, row, isExpanded, hasBeenExpanded, isLeaf);
                  if (bounds.y + bounds.height >= endY) {
                     done = true;
                  }
               } else {
                  done = true;
               }

               row++;
            }
         }

         this.paintDropLine(g);
         this.rendererPane.removeAll();
         this.drawingCache.clear();
      }
   }

   @Override
   public void setExpandedIcon(Icon newG) {
      super.setExpandedIcon(this.expandedIcon);
   }

   @Override
   public void setCollapsedIcon(Icon newG) {
      super.setCollapsedIcon(this.collapsedIcon);
   }

   static int cardX(int rowX) {
      return rowX / 2;
   }

   static boolean isCardRow(Object node) {
      return node instanceof TaskTreeNode;
   }

   @Override
   public Rectangle getPathBounds(JTree tree, TreePath path) {
      Rectangle bounds = super.getPathBounds(tree, path);
      if (bounds != null && tree.getModel() != null) {
         if (isCardRow(path.getLastPathComponent())) {
            bounds.x = cardX(bounds.x);
            bounds.width = this.cardRowWidth(bounds.x);
         }

         return bounds;
      } else {
         return bounds;
      }
   }

   int cardRowWidth(int cardLeft) {
      int treeWidth = this.tree == null ? 0 : this.tree.getWidth();
      return treeWidth <= 0 ? TaskCardBuilder.getCardWidth() : CardWidth.ofRow(treeWidth, cardLeft);
   }

   private Rectangle getPathBounds(TreePath path, Insets insets, Rectangle bounds, boolean isLeaf, int maxWidth) {
      bounds = this.treeState.getBounds(path, bounds);
      if (bounds != null) {
         bounds.x = bounds.x + insets.left;
         bounds.y = bounds.y + insets.top;
      }

      if (isLeaf && bounds != null) {
         bounds.x = cardX(bounds.x);
         bounds.width = this.cardRowWidth(bounds.x);
      } else if (bounds != null) {
         bounds.width = maxWidth;
      }

      return bounds;
   }
}
