package com.onehumanawa.cfhcore.content.slate.core.layout.editor;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.screen.ScreenIds;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateIconButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.popup.MenuPopup;
import com.onehumanawa.cfhcore.content.slate.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

final class EditorToolbar {
   private static final int SIZE = 20;
   private static final int GAP = 2;
   private static final int SEP = 5;
   private final EditorOverlay ed;
   private final List<SlateIconButton> left = new ArrayList<>();
   private final List<Runnable> leftActions = new ArrayList<>();
   private final List<Icon> leftIcons = new ArrayList<>();
   private final List<Integer> separatorsAfter = List.of(0, 2, 4, 7);
   private final List<SlateIconButton> right = new ArrayList<>();
   private final List<AbstractWidget> placed = new ArrayList<>();
   private final List<Integer> separatorX = new ArrayList<>();
   private final SlateIconButton undoB;
   private final SlateIconButton redoB;
   private final SlateIconButton gridB;
   private final SlateIconButton snapB;
   private final SlateIconButton layersB;
   private final SlateIconButton propsB;
   private final SlateIconButton previewB;
   private final SlateIconButton saveB;
   private final SlateIconButton moreB;
   private int width;
   private int visibleLeft;
   private int labelX;
   private int labelW;
   @Nullable
   private AbstractWidget pressed;

   EditorToolbar(EditorOverlay ed) {
      this.ed = ed;
      this.add(Icon.PLUS, "toolbar.add", () -> ed.openAddPalette(4, 24));
      this.undoB = this.add(Icon.UNDO, "toolbar.undo", ed::undo);
      this.redoB = this.add(Icon.REDO, "toolbar.redo", ed::redo);
      this.gridB = this.add(Icon.GRID, "toolbar.grid", ed::toggleGrid);
      this.snapB = this.add(Icon.SNAP, "toolbar.snap", ed::toggleSnap);
      this.layersB = this.add(Icon.LAYERS, "toolbar.layers", ed::toggleLayers);
      this.propsB = this.add(Icon.SLIDERS, "toolbar.properties", ed::toggleProps);
      this.previewB = this.add(Icon.EYE, "toolbar.preview", ed::togglePreview);
      this.add(Icon.IMAGE, "toolbar.background", ed::showBackground);
      this.add(Icon.REFRESH, "toolbar.reset", ed::resetScreen);
      this.add(Icon.EXPORT, "toolbar.export", ed::exportLayout);
      this.add(Icon.IMPORT, "toolbar.import", ed::importLayout);
      this.add(Icon.MONITOR, "toolbar.new_screen", ed::newCustomScreen);
      this.saveB = new SlateIconButton(0, 0, 20, Icon.SAVE, EditorText.t("toolbar.save"), ed::save);
      this.right.add(this.saveB);
      this.right.add(new SlateIconButton(0, 0, 20, Icon.EXIT, EditorText.t("toolbar.exit"), () -> ed.requestExit(null)));
      this.moreB = new SlateIconButton(0, 0, 20, Icon.DOTS, EditorText.t("toolbar.more"), this::openMore);
   }

   private SlateIconButton add(Icon icon, String key, Runnable action) {
      SlateIconButton b = new SlateIconButton(0, 0, 20, icon, EditorText.t(key), action);
      this.left.add(b);
      this.leftActions.add(action);
      this.leftIcons.add(icon);
      return b;
   }

   private int leftWidth(int n) {
      int w = n * 22;

      for (int s : this.separatorsAfter) {
         if (s < n - 1) {
            w += 5;
         }
      }

      return w;
   }

   void relayout(int width) {
      this.width = width;
      int y = 2;
      this.placed.clear();
      this.separatorX.clear();
      int rightW = this.right.size() * 22;
      int rx = width - 4;

      for (int i = this.right.size() - 1; i >= 0; i--) {
         rx -= 20;
         this.right.get(i).setX(rx);
         this.right.get(i).setY(2);
         rx -= 2;
      }

      int avail = width - 8 - rightW - 64;
      this.visibleLeft = this.left.size();
      if (this.leftWidth(this.visibleLeft) > avail) {
         avail -= 22;

         while (this.visibleLeft > 1 && this.leftWidth(this.visibleLeft) > avail) {
            this.visibleLeft--;
         }
      }

      int x = 4;

      for (int i = 0; i < this.visibleLeft; i++) {
         SlateIconButton b = this.left.get(i);
         b.setX(x);
         b.setY(2);
         this.placed.add(b);
         x += 22;
         if (this.separatorsAfter.contains(i) && i < this.visibleLeft - 1) {
            this.separatorX.add(x + 1);
            x += 5;
         }
      }

      if (this.visibleLeft < this.left.size()) {
         this.moreB.setX(x);
         this.moreB.setY(2);
         this.placed.add(this.moreB);
         x += 22;
      }

      this.labelX = x + 4;
      this.labelW = width - rightW - 8 - this.labelX;
      this.placed.addAll(this.right);
   }

   private void openMore() {
      List<MenuPopup.Item> items = new ArrayList<>();

      for (int i = this.visibleLeft; i < this.left.size(); i++) {
         items.add(MenuPopup.Item.of(this.left.get(i).getMessage(), this.leftIcons.get(i), this.leftActions.get(i)));
      }

      Popups.open(new MenuPopup(this.moreB.getX(), 24, items, 140));
   }

   boolean contains(double mx, double my) {
      return my >= 0.0 && my < 24.0 && mx >= 0.0 && mx < (double)this.width;
   }

   void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      EditorSession s = this.ed.session();
      this.undoB.enabled(s.canUndo());
      this.redoB.enabled(s.canRedo());
      this.gridB.toggled(this.ed.canvas().grid);
      this.snapB.toggled(this.ed.canvas().snap);
      this.layersB.toggled(this.ed.showLayers());
      this.propsB.toggled(this.ed.showProps());
      this.previewB.toggled(false);
      this.saveB.enabled(true);
      EditorStyle.panel(g, 0, 0, this.width, 24);

      for (int sx : this.separatorX) {
         SlateDraw.vline(g, sx, 5, 14, Colors.withAlpha(EditorStyle.panelBorder(), 192));
      }

      for (AbstractWidget w : this.placed) {
         w.render(g, mouseX, mouseY, partialTick);
      }

      if (this.labelW > 30) {
         String id = s.layoutId;
         String name = id.startsWith("custom:") ? id.substring(7) : ScreenIds.display(id);
         Component label = Component.literal(name + (s.dirty() ? " •" : ""));
         int nw = Math.min(SlateDraw.width(label), this.labelW);
         g.drawString(SlateDraw.font(), SlateDraw.truncate(label, this.labelW), this.labelX, 8, EditorStyle.text(), EditorStyle.vanilla());
         int rest = this.labelW - nw - 6;
         if (rest > 40) {
            g.drawString(SlateDraw.font(), SlateDraw.truncate(Component.literal(id), rest), this.labelX + nw + 6, 8, EditorStyle.dim(), false);
         }
      }
   }

   boolean mouseClicked(double mx, double my, int button) {
      this.pressed = null;

      for (AbstractWidget w : this.placed) {
         if (w.mouseClicked(mx, my, button)) {
            this.pressed = w;
            return true;
         }
      }

      return false;
   }

   void mouseReleased(double mx, double my, int button) {
      if (this.pressed != null) {
         this.pressed.mouseReleased(mx, my, button);
      }

      this.pressed = null;
   }
}
