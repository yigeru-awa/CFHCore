package com.onehumanawa.cfhcore.content.slate.core.client.media;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Anim;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Ease;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icons;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.layout.ui.Rect;
import com.onehumanawa.cfhcore.content.slate.core.media.Attachment;
import com.onehumanawa.cfhcore.content.slate.core.media.GifSearch;
import com.onehumanawa.cfhcore.content.slate.core.media.GifStore;
import com.onehumanawa.cfhcore.content.slate.core.media.MediaCache;
import com.onehumanawa.cfhcore.content.slate.core.screen.SlateScreen;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSounds;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateTabStrip;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateTextField;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToasts;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateTooltips;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class GifLibraryScreen extends SlateScreen {
   private static final int CARD = 72;
   private static final int GAP = 6;
   private static GifLibraryScreen.Tab tab = GifLibraryScreen.Tab.FAVORITES;
   private static List<String> searchResults = List.of();
   private static String lastQuery = "";
   private static boolean trendingLoaded;
   private final Consumer<String> onPick;
   private final Anim scroll = new Anim(0.0F, 160, Ease.OUT_CUBIC);
   private SlateTabStrip tabs;
   private SlateTextField field;
   private SlateButton action;
   private List<String> urls = List.of();
   private boolean searching;
   private GifSearch.Result.State searchState = GifSearch.Result.State.OK;
   private int gridTop;
   private int gridBottom;
   private int hoverIndex = -1;

   public GifLibraryScreen(@Nullable Screen parent, Consumer<String> onPick) {
      super(Component.translatable("slate.gifs.title"), parent);
      this.onPick = onPick;
      this.maxContentWidth = 560;
   }

   @Override
   protected void build() {
      Rect c = this.contentRect();
      this.tabs = this.add(
         new SlateTabStrip(
            c.x(),
            c.y() + 2,
            Math.min(c.w(), 240),
            List.of(
               new SlateTabStrip.Tab(Component.translatable("slate.gifs.search"), Icon.SEARCH),
               new SlateTabStrip.Tab(Component.translatable("slate.gifs.favorites"), Icon.STAR),
               new SlateTabStrip.Tab(Component.translatable("slate.gifs.recent"), Icon.HISTORY)
            ),
            tab.ordinal(),
            i -> this.switchTab(GifLibraryScreen.Tab.values()[i])
         )
      );
      int fy = c.y() + 30;
      this.field = this.add(new SlateTextField(c.x(), fy, c.w() - 92, 20, Component.translatable("slate.gifs.title")));
      this.field.maxLength(512);
      this.field.onEnter(this::onAction);
      this.action = this.add(new SlateButton(c.right() - 86, fy, 86, 20, Component.empty(), this::onAction).variant(SlateButton.Variant.PRIMARY));
      this.gridTop = fy + 28;
      this.gridBottom = c.bottom();
      this.applyTabChrome();
      this.refresh();
      if (tab == GifLibraryScreen.Tab.SEARCH && searchResults.isEmpty() && !trendingLoaded && GifSearch.hasKey()) {
         this.loadTrending();
      }
   }

   private void switchTab(GifLibraryScreen.Tab t) {
      tab = t;
      this.scroll.snap(0.0F);
      this.applyTabChrome();
      this.refresh();
      if (t == GifLibraryScreen.Tab.SEARCH && searchResults.isEmpty() && !trendingLoaded && GifSearch.hasKey()) {
         this.loadTrending();
      }
   }

   private void applyTabChrome() {
      if (tab == GifLibraryScreen.Tab.SEARCH) {
         this.field.placeholder(Component.translatable("slate.gifs.search_hint"));
         this.field.icon(Icon.SEARCH);
         this.field.setValue(lastQuery);
         this.action.setMessage(Component.translatable("slate.gifs.go"));
         this.action.icon(Icon.SEARCH);
      } else {
         this.field.placeholder(Component.translatable("slate.gifs.url_hint"));
         this.field.icon(Icon.LINK);
         this.field.setValue("");
         this.action.setMessage(Component.translatable("slate.gifs.add"));
         this.action.icon(Icon.PLUS);
      }

      this.field.setInvalid(false);
   }

   private void onAction() {
      if (tab == GifLibraryScreen.Tab.SEARCH && !this.field.getValue().trim().startsWith("http")) {
         this.runSearch();
      } else {
         String url = this.field.getValue().trim();
         if (url.startsWith("http")) {
            if (Attachment.parse(url, true).stream().noneMatch(Attachment::isImage)) {
               this.field.setInvalid(true);
               SlateToasts.show(Component.translatable("slate.gifs.not_a_file"), Component.translatable("slate.gifs.not_a_file.body"), Icon.WARNING);
               return;
            }

            if (!GifStore.isFavorite(url)) {
               GifStore.toggleFavorite(url);
            }

            this.field.setValue("");
            this.switchTab(GifLibraryScreen.Tab.FAVORITES);
            this.tabs.select(GifLibraryScreen.Tab.FAVORITES.ordinal());
         } else {
            this.field.setInvalid(true);
         }
      }
   }

   private void runSearch() {
      String q = this.field.getValue().trim();
      if (!this.searching) {
         if (q.isEmpty()) {
            this.loadTrending();
         } else {
            lastQuery = q;
            this.searching = true;
            GifSearch.search(q, result -> {
               this.searching = false;
               this.searchState = result.state();
               searchResults = result.urls();
               if (tab == GifLibraryScreen.Tab.SEARCH) {
                  this.refresh();
               }
            });
         }
      }
   }

   private void loadTrending() {
      if (!this.searching) {
         this.searching = true;
         trendingLoaded = true;
         GifSearch.trending(result -> {
            this.searching = false;
            this.searchState = result.state();
            if (result.state() != GifSearch.Result.State.OK) {
               trendingLoaded = false;
            }

            if (result.state() == GifSearch.Result.State.OK && searchResults.isEmpty()) {
               searchResults = result.urls();
            }

            if (tab == GifLibraryScreen.Tab.SEARCH) {
               this.refresh();
            }
         });
      }
   }

   private void refresh() {
      this.urls = switch (tab) {
         case SEARCH -> searchResults;
         case FAVORITES -> GifStore.favorites();
         case RECENT -> GifStore.recent();
      };
      this.scroll.set(Math.min(this.scroll.target(), (float)this.maxScroll()));
   }

   private Rect grid() {
      Rect c = this.contentRect();
      return new Rect(c.x(), this.gridTop, c.w(), Math.max(0, this.gridBottom - this.gridTop));
   }

   private int columns() {
      return Math.max(1, (this.grid().w() + 6) / 78);
   }

   private int contentHeight() {
      int rows = (this.urls.size() + this.columns() - 1) / this.columns();
      return rows * 78;
   }

   private int maxScroll() {
      return Math.max(0, this.contentHeight() - this.grid().h());
   }

   private int cardX(int i) {
      Rect gr = this.grid();
      int cols = this.columns();
      int used = cols * 78 - 6;
      return gr.x() + (gr.w() - used) / 2 + i % cols * 78;
   }

   private int cardY(int i) {
      return this.grid().y() + i / this.columns() * 78 - Math.round(this.scroll.get());
   }

   private int cardAt(double mx, double my) {
      Rect gr = this.grid();
      if (!gr.contains(mx, my)) {
         return -1;
      } else {
         for (int i = 0; i < this.urls.size(); i++) {
            int x = this.cardX(i);
            int y = this.cardY(i);
            if (mx >= (double)x && mx < (double)(x + 72) && my >= (double)y && my < (double)(y + 72)) {
               return i;
            }
         }

         return -1;
      }
   }

   @Override
   protected void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Theme t = Theme.current();
      Palette p = t.palette();
      Rect gr = this.grid();
      this.hoverIndex = this.cardAt((double)mouseX, (double)mouseY);
      if (!this.urls.isEmpty()) {
         SlateDraw.scissor(g, gr.x(), gr.y(), gr.w(), gr.h());

         for (int i = 0; i < this.urls.size(); i++) {
            int x = this.cardX(i);
            int y = this.cardY(i);
            if (y <= gr.bottom() && y + 72 >= gr.y()) {
               this.drawCard(g, this.urls.get(i), x, y, i == this.hoverIndex, mouseX, mouseY);
            }
         }

         SlateDraw.unscissor(g);
         if (this.maxScroll() > 0) {
            int bx = gr.right() - 3;
            int barH = Math.max(12, (int)((long)gr.h() * (long)gr.h() / (long)Math.max(1, this.contentHeight())));
            int barY = gr.y() + (int)((float)(gr.h() - barH) * (this.scroll.get() / (float)Math.max(1, this.maxScroll())));
            SlateDraw.pixelRound(g, bx, gr.y(), 3, gr.h(), Colors.withAlpha(t.isVanilla() ? -16777216 : p.surface(), 128), 1);
            SlateDraw.pixelRound(g, bx, barY, 3, barH, t.isVanilla() ? -4144960 : p.borderStrong(), 1);
         }

         if (this.hoverIndex >= 0) {
            String url = this.urls.get(this.hoverIndex);
            boolean onStar = this.onStar(this.hoverIndex, (double)mouseX, (double)mouseY);
            SlateTooltips.request(
               Component.translatable(onStar ? (GifStore.isFavorite(url) ? "slate.gifs.unstar" : "slate.gifs.star") : "slate.gifs.send"), null
            );
         }
      } else {
         Component msg;
         if (tab == GifLibraryScreen.Tab.SEARCH) {
            msg = this.searching
               ? Component.translatable("slate.media.loading")
               : (
                  this.searchState == GifSearch.Result.State.NO_KEY
                     ? Component.translatable("slate.gifs.no_key")
                     : (
                        this.searchState == GifSearch.Result.State.ERROR
                           ? Component.translatable("slate.gifs.search_error")
                           : (
                              this.searchState == GifSearch.Result.State.UNAVAILABLE
                                 ? Component.translatable("slate.gifs.search_unavailable")
                                 : Component.translatable("slate.gifs.search_prompt")
                           )
                     )
               );
         } else {
            msg = Component.translatable(tab == GifLibraryScreen.Tab.FAVORITES ? "slate.gifs.empty_favorites" : "slate.gifs.empty_recent");
         }

         int y = gr.centerY() - 4;

         for (FormattedCharSequence line : this.font.split(msg, Math.min(300, gr.w() - 20))) {
            g.drawString(this.font, line, gr.centerX() - this.font.width(line) / 2, y, p.textMuted(), t.isVanilla());
            y += 11;
         }
      }
   }

   private boolean onStar(int i, double mx, double my) {
      int x = this.cardX(i);
      int y = this.cardY(i);
      return mx >= (double)(x + 72 - 16) && mx < (double)(x + 72) && my >= (double)y && my < (double)(y + 16);
   }

   private void drawCard(GuiGraphics g, String url, int x, int y, boolean hover, int mouseX, int mouseY) {
      Theme t = Theme.current();
      Palette p = t.palette();
      if (t.isVanilla()) {
         g.fill(x, y, x + 72, y + 72, -1879048192);
         SlateDraw.outline(g, x, y, 72, 72, hover ? -1 : -12566464, 0);
      } else {
         SlateDraw.pixelRound(g, x, y, 72, 72, t.panel(hover ? p.surfaceHover() : p.surface()), t.radius());
         SlateDraw.outline(g, x, y, 72, 72, hover ? p.accent() : p.border(), t.radius());
      }

      MediaCache.Entry e = MediaCache.get(new Attachment(Attachment.Kind.IMAGE_URL, Attachment.idForUrl(url), url, 0));
      SlateDraw.scissor(g, x + 1, Math.max(this.grid().y(), y + 1), 70, 70);
      MediaDraw.drawFit(g, e, x + 2, y + 2, 68, 68, 1.0F, true, true);
      SlateDraw.unscissor(g);
      boolean fav = GifStore.isFavorite(url);
      boolean starHover = hover && this.onStar(this.urls.indexOf(url), (double)mouseX, (double)mouseY);
      if (fav || hover) {
         g.fill(x + 72 - 15, y + 1, x + 72 - 1, y + 15, Integer.MIN_VALUE);
         Icons.draw(
            g,
            fav ? Icon.STAR_FILLED : Icon.STAR,
            x + 72 - 14,
            y + 2,
            12,
            fav ? Colors.withAlpha(p.warning(), starHover ? 255 : 224) : Colors.withAlpha(-1, starHover ? 255 : 160)
         );
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      int i = this.cardAt(mouseX, mouseY);
      if (i >= 0 && button == 0) {
         String url = this.urls.get(i);
         if (this.onStar(i, mouseX, mouseY)) {
            GifStore.toggleFavorite(url);
            SlateSounds.tick();
            this.refresh();
            return true;
         } else {
            SlateSounds.click();
            GifStore.noteRecent(url);
            if (this.onPick != null) {
               this.onPick.accept(url);
            }

            this.back();
            return true;
         }
      } else if (i >= 0 && button == 1) {
         GifStore.toggleFavorite(this.urls.get(i));
         SlateSounds.tick();
         this.refresh();
         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
      if (super.mouseScrolled(mouseX, mouseY, dx, dy)) {
         return true;
      } else if (!this.grid().contains(mouseX, mouseY) && mouseY < (double)this.gridTop) {
         return false;
      } else {
         this.scroll.set(Mth.clamp((float)((double)this.scroll.target() - dy * 78.0 / 2.0), 0.0F, (float)this.maxScroll()));
         return true;
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private static enum Tab {
      SEARCH,
      FAVORITES,
      RECENT;
   }
}
