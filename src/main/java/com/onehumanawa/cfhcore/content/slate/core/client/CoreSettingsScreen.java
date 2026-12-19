package com.onehumanawa.cfhcore.content.slate.core.client;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.client.settings.LayoutStyleRows;
import com.onehumanawa.cfhcore.content.slate.core.client.settings.MenuSlotRow;
import com.onehumanawa.cfhcore.content.slate.core.client.settings.SettingRow;
import com.onehumanawa.cfhcore.content.slate.core.client.setup.SlateSetupScreen;
import com.onehumanawa.cfhcore.content.slate.core.compat.maps.MapMenus;
import com.onehumanawa.cfhcore.content.slate.core.config.CoreConfig;
import com.onehumanawa.cfhcore.content.slate.core.config.JsonConfig;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.ui.Flow;
import com.onehumanawa.cfhcore.content.slate.core.layout.ui.Rect;
import com.onehumanawa.cfhcore.content.slate.core.module.Modules;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import com.onehumanawa.cfhcore.content.slate.core.screen.ContainerMotion;
import com.onehumanawa.cfhcore.content.slate.core.screen.MenuBackdrop;
import com.onehumanawa.cfhcore.content.slate.core.screen.Reskin;
import com.onehumanawa.cfhcore.content.slate.core.screen.SlateScreen;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.EarlyWindowProps;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlot;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateCard;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateCheckbox;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateColorField;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateDropdown;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateLabel;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateModal;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateProgress;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateScrollPanel;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSegmented;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSlider;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSwatches;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateTextField;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToasts;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToggle;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class CoreSettingsScreen extends SlateScreen {
   private static final int CARD_PAD = 10;
   private static final int ROW_GAP = 6;
   private static final int CARD_GAP = 8;
   private SlateSwatches swatches;
   private SlateColorField customColor;
   @Nullable
   private SlateScrollPanel panel;

   public CoreSettingsScreen(@Nullable Screen parent) {
      super(Component.translatable("slate.settings.title"), parent);
      this.maxContentWidth = 400;
   }

   public void rebuildWidgets() {
      double scroll = this.panel != null ? this.panel.scrollAmount() : 0.0;
      super.rebuildWidgets();
      if (this.panel != null && scroll > 0.0) {
         this.panel.snapScroll(scroll);
      }
   }

   @Override
   protected void build() {
      Rect c = this.contentRect();
      CoreConfig cfg = Slate.config();
      this.panel = this.add(new SlateScrollPanel(c.x(), c.y(), c.w(), c.h()).padding(4));
      int w = this.panel.innerWidth();
      int y = 0;
      CoreSettingsScreen.Section preview = new CoreSettingsScreen.Section(w, Component.translatable("slate.settings.section.preview"));
      int half = (preview.rowW - 6) / 2;
      SlateButton primary = new SlateButton(0, 0, half, Component.translatable("slate.settings.preview.primary"), () -> {
      }).variant(SlateButton.Variant.PRIMARY).icon(Icon.SPARKLE);
      SlateButton secondary = new SlateButton(half + 6, 0, half, Component.translatable("slate.settings.preview.secondary"), () -> {
      });
      preview.row(primary);
      preview.card.add(secondary, 10 + half + 6, primary.getY());
      preview.row(new SlateToggle(0, 0, half, Component.translatable("slate.settings.preview.toggle"), true, v -> {
      }));
      SlateTextField field = new SlateTextField(half + 6, 0, half, Component.translatable("slate.settings.preview.field"))
         .placeholder(Component.translatable("slate.settings.preview.field"))
         .clearButton(true);
      preview.card.add(field, 10 + half + 6, preview.flow.y() - 12 - 14);
      preview.row(new SlateCheckbox(0, 0, half, Component.translatable("slate.settings.preview.checkbox"), true, v -> {
      }));
      SlateProgress progress = new SlateProgress(half + 6, 0, half, 6).snap(0.66F);
      preview.card.add(progress, 10 + half + 6, preview.flow.y() - 6 - 16 + 5);
      this.panel.add(preview.finish(), 0, y);
      y += preview.card.getHeight() + 8;
      if (Modules.isLoaded("slate_config")) {
         CoreSettingsScreen.Section modes = new CoreSettingsScreen.Section(w, Component.translatable("slate.settings.section.modes"));
         modes.row(new SlateLabel(0, 0, modes.rowW, Component.translatable("slate.settings.in_config")).style(SlateLabel.Style.MUTED).wrap(true));
         modes.flow.skip(2);
         modes.row(
            new SlateButton(0, 0, 200, Component.translatable("slate.settings.open_interface"), () -> CoreActions.openScreen("slate_config:hub/interface"))
               .icon(Icon.SLIDERS)
               .variant(SlateButton.Variant.SECONDARY)
         );
         this.panel.add(modes.finish(), 0, y);
         y += modes.card.getHeight() + 8;
      } else {
         CoreSettingsScreen.Section modes = new CoreSettingsScreen.Section(w, Component.translatable("slate.settings.section.modes"));
         modes.row(
            SettingRow.of(
               modes.rowW,
               LayoutStyleRows.layoutLabel(),
               null,
               LayoutStyleRows.layoutSegmented(0, 0, SettingRow.controlWidth(modes.rowW), l -> this.rebuildWidgets()),
               LayoutStyleRows.layoutDescription(cfg.layout())
            )
         );
         modes.flow.skip(2);
         modes.row(
            SettingRow.of(
               modes.rowW,
               LayoutStyleRows.styleLabel(),
               null,
               LayoutStyleRows.styleSegmented(0, 0, SettingRow.controlWidth(modes.rowW), s -> this.rebuildWidgets()),
               LayoutStyleRows.styleDescription(cfg.style())
            )
         );
         modes.flow.skip(2);
         modes.row(LayoutStyleRows.containersToggle(0, 0, modes.rowW, v -> this.rebuildWidgets()));
         modes.row(new SlateLabel(0, 0, modes.rowW, Component.translatable("slate.setup.containers.desc")).style(SlateLabel.Style.MUTED).wrap(true));
         modes.flow.skip(4);
         modes.row(
            new SlateButton(0, 0, 130, 16, Component.translatable("slate.settings.run_setup"), () -> this.minecraft.setScreen(new SlateSetupScreen(this)))
               .icon(Icon.SPARKLE)
               .variant(SlateButton.Variant.GHOST)
               .leftAligned()
         );
         this.panel.add(modes.finish(), 0, y);
         y += modes.card.getHeight() + 8;
         CoreSettingsScreen.Section menus = new CoreSettingsScreen.Section(w, Component.translatable("slate.settings.menus"));
         menus.row(new SlateLabel(0, 0, menus.rowW, Component.translatable("slate.settings.menus.desc")).style(SlateLabel.Style.MUTED).wrap(true));
         menus.flow.skip(2);

         for (MenuSlot slot : MenuSlots.all()) {
            menus.row(new MenuSlotRow(menus.rowW, slot, this::rebuildWidgets));
            if ("slate:loading".equals(slot.id())
               && (MenuSlots.uiModuleLoaded() || MenuSlots.windowAlone(slot.id()))
               && SlatePlatform.get().isModLoaded("create")) {
               menus.row(new SlateLabel(0, 0, menus.rowW, Component.translatable("slate.settings.startup_scene")).style(SlateLabel.Style.MUTED));
               menus.row(
                  new SlateSegmented<>(
                        0,
                        0,
                        menus.rowW,
                        List.of("factory", "island"),
                        "island".equalsIgnoreCase(cfg.startupScene) ? "island" : "factory",
                        s -> Component.translatable("slate.startup_scene." + s),
                        s -> this.save(x -> x.startupScene = s)
                     )
                     .tip(Component.translatable("slate.settings.startup_scene.tip"))
               );
               menus.flow.skip(4);
            }

            if ("slate:loading".equals(slot.id())) {
               menus.row(new SlateToggle(0, 0, menus.rowW, Component.translatable("slate.settings.startup_timer"), cfg.startupTimer, v -> {
                  this.save(x -> x.startupTimer = v);
                  EarlyWindowProps.write();
               }).tip(Component.translatable("slate.settings.startup_timer.tip")));
            }
         }

         this.panel.add(menus.finish(), 0, y);
         y += menus.card.getHeight() + 8;
      }

      CoreSettingsScreen.Section look = new CoreSettingsScreen.Section(w, Component.translatable("slate.settings.section.look"));
      look.row(new SlateLabel(0, 0, look.rowW, Component.translatable("slate.settings.accent")).style(SlateLabel.Style.MUTED));
      int accent = Colors.fromHex(cfg.accent, -7726052);
      this.swatches = look.row(new SlateSwatches(0, 0, look.rowW, Palette.ACCENTS, accent, argb -> {
         this.save(x -> x.accent = Colors.toHex(argb));
         if (this.customColor != null) {
            this.customColor.setColor(argb);
         }
      }));
      this.customColor = look.row(new SlateColorField(0, 0, look.rowW, accent, argb -> {
         this.save(x -> x.accent = Colors.toHex(argb));
         if (this.swatches != null) {
            this.swatches.setSelectedColor(argb);
         }
      }));
      look.flow.skip(2);
      look.row(
         new SlateSlider(
               0,
               0,
               look.rowW,
               Component.translatable("slate.settings.radius"),
               0.0,
               4.0,
               1.0,
               (double)cfg.radius,
               v -> Integer.toString((int)v) + " px",
               v -> this.save(x -> x.radius = (int)v)
            )
            .compact(true)
      );
      look.row(new SlateLabel(0, 0, look.rowW, Component.translatable("slate.settings.cursor")).style(SlateLabel.Style.MUTED));
      look.row(
         new SlateSegmented<>(
               0, 0, look.rowW, List.of(SlateCursor.Style.values()), SlateCursor.style(), SlateCursor.Style::title, s -> this.save(x -> x.cursor = s.name())
            )
            .tip(Component.translatable("slate.settings.cursor.tip"))
      );
      look.row(new SlateToggle(0, 0, look.rowW, Component.translatable("slate.settings.blur_in_game"), cfg.blurInGame, v -> this.save(x -> x.blurInGame = v)));
      SlateToggle translucent = new SlateToggle(
         0, 0, look.rowW, Component.translatable("slate.settings.translucent_panels"), cfg.translucentPanels, v -> this.save(x -> x.translucentPanels = v)
      );
      translucent.tip(Component.translatable("slate.settings.translucent_panels.tip"));
      translucent.active = cfg.customStyle();
      look.row(translucent);
      look.row(new SlateToggle(0, 0, look.rowW, Component.translatable("slate.settings.compact_auto_scale"), cfg.compactAutoScale, v -> {
         this.save(x -> x.compactAutoScale = v);
         if ((Integer)this.minecraft.options.guiScale().get() == 0) {
            this.minecraft.tell(this.minecraft::resizeDisplay);
         }
      }).tip(Component.translatable("slate.settings.compact_auto_scale.tip")));
      if (MenuSlots.uiModuleLoaded()) {
         look.row(new SlateLabel(0, 0, look.rowW, Component.translatable("slate.settings.menu_background")).style(SlateLabel.Style.MUTED));
         look.row(
            new SlateSegmented<>(
                  0,
                  0,
                  look.rowW,
                  List.of(MenuBackdrop.Kind.values()),
                  MenuBackdrop.Kind.of(cfg.menuBackground),
                  MenuBackdrop.Kind::title,
                  k -> this.save(x -> x.menuBackground = k.id())
               )
               .optionTip(k -> Component.translatable("slate.menu_background." + k.id() + ".tip"))
         );
      }

      this.panel.add(look.finish(), 0, y);
      y += look.card.getHeight() + 8;
      CoreSettingsScreen.Section motion = new CoreSettingsScreen.Section(w, Component.translatable("slate.settings.section.motion"));
      motion.row(
         new SlateSlider(
               0,
               0,
               motion.rowW,
               Component.translatable("slate.settings.motion"),
               0.0,
               2.0,
               0.25,
               cfg.motion,
               v -> v <= 0.0 ? Component.translatable("slate.settings.motion.off").getString() : "%.2fx".formatted(v),
               v -> this.save(x -> x.motion = v)
            )
            .compact(true)
      );
      motion.row(
         new SlateToggle(0, 0, motion.rowW, Component.translatable("slate.settings.transitions"), cfg.transitions, v -> this.save(x -> x.transitions = v))
      );
      SlateSlider openMs = new SlateSlider(
            0,
            0,
            motion.rowW,
            Component.translatable("slate.settings.container_open_ms"),
            60.0,
            300.0,
            10.0,
            (double)cfg.containerOpenMs,
            v -> (int)v + " ms",
            v -> this.save(x -> x.containerOpenMs = (int)v)
         )
         .compact(true);
      openMs.active = ContainerMotion.Style.parse(cfg.containerOpen) != ContainerMotion.Style.OFF;
      motion.row(new SlateLabel(0, 0, motion.rowW, Component.translatable("slate.settings.container_open")).style(SlateLabel.Style.MUTED));
      motion.row(
         new SlateSegmented<>(
               0,
               0,
               motion.rowW,
               List.of(ContainerMotion.Style.values()),
               ContainerMotion.Style.parse(cfg.containerOpen),
               s -> Component.translatable("slate.container_open." + s.key()),
               s -> {
                  this.save(x -> x.containerOpen = s.name());
                  openMs.active = s != ContainerMotion.Style.OFF;
               }
            )
            .tip(Component.translatable("slate.settings.container_open.tip"))
      );
      motion.row(openMs);
      motion.row(new SlateToggle(0, 0, motion.rowW, Component.translatable("slate.settings.ui_sounds"), cfg.uiSounds, v -> this.save(x -> x.uiSounds = v)));
      motion.row(new SlateToggle(0, 0, motion.rowW - 90, Component.translatable("slate.settings.toasts"), cfg.toasts, v -> this.save(x -> x.toasts = v)));
      SlateButton test = new SlateButton(
            0,
            0,
            84,
            16,
            Component.translatable("slate.settings.test_toast"),
            () -> SlateToasts.show(Component.translatable("slate.toast.test.title"), Component.translatable("slate.toast.test.body"), Icon.BELL)
         )
         .variant(SlateButton.Variant.GHOST)
         .icon(Icon.BELL);
      motion.card.add(test, 10 + motion.rowW - 84, motion.flow.y() - 6 - 18);
      this.panel.add(motion.finish(), 0, y);
      y += motion.card.getHeight() + 8;
      CoreSettingsScreen.Section inventory = new CoreSettingsScreen.Section(w, Component.translatable("slate.settings.section.inventory"));
      inventory.row(
         new SlateToggle(
               0, 0, inventory.rowW, Component.translatable("slate.settings.quick_actions"), cfg.quickActions, v -> this.save(x -> x.quickActions = v)
            )
            .tip(Component.translatable("slate.settings.quick_actions.tip"))
      );
      this.panel.add(inventory.finish(), 0, y);
      y += inventory.card.getHeight() + 8;
      CoreSettingsScreen.Section restyle = new CoreSettingsScreen.Section(w, Component.translatable("slate.settings.section.restyle"));
      restyle.row(new SlateLabel(0, 0, restyle.rowW, Component.translatable("slate.settings.restyle.hint")).style(SlateLabel.Style.MUTED).wrap(true));
      restyle.row(
         new SlateDropdown<>(
               0,
               0,
               restyle.rowW,
               List.of("VANILLA_AND_SLATE", "ALLOWLIST", "ALL_NON_CONTAINER", "NONE"),
               cfg.reskinScope,
               s -> Component.translatable("slate.reskin." + s.toLowerCase(Locale.ROOT)),
               s -> {
                  this.save(x -> x.reskinScope = s);
                  Reskin.invalidate();
               }
            )
            .label(Component.translatable("slate.settings.reskin_scope"))
      );
      this.panel.add(restyle.finish(), 0, y);
      y += restyle.card.getHeight() + 8;
      List<AbstractWidget> places = MapMenus.settingRows(w - 20);
      if (!places.isEmpty()) {
         CoreSettingsScreen.Section maps = new CoreSettingsScreen.Section(w, MapMenus.settingsTitle());

         for (AbstractWidget row : places) {
            maps.row(row);
         }

         this.panel.add(maps.finish(), 0, y);
         y += maps.card.getHeight() + 8;
      }

      CoreSettingsScreen.Section devSec = new CoreSettingsScreen.Section(w, Component.translatable("slate.settings.section.dev"));
      devSec.row(
         new SlateToggle(0, 0, devSec.rowW, Component.translatable("slate.settings.dev_mode"), cfg.devMode, v -> this.save(x -> x.devMode = v))
            .tip(Component.translatable("slate.settings.dev_mode.tip"))
      );
      devSec.row(new SlateToggle(0, 0, devSec.rowW, Component.translatable("slate.settings.dev_grid"), cfg.devGrid, v -> this.save(x -> x.devGrid = v)));
      devSec.row(
         new SlateSlider(
               0,
               0,
               devSec.rowW,
               Component.translatable("slate.settings.dev_snap"),
               1.0,
               16.0,
               1.0,
               (double)cfg.devSnap,
               v -> Integer.toString((int)v) + " px",
               v -> this.save(x -> x.devSnap = (int)v)
            )
            .compact(true)
      );
      devSec.row(
         new SlateDropdown<>(
               0,
               0,
               devSec.rowW,
               List.of(DevModeButton.Place.values()),
               DevModeButton.place(),
               DevModeButton.Place::title,
               p -> this.save(x -> x.devPencil = p.name())
            )
            .label(Component.translatable("slate.settings.dev_pencil"))
            .tip(Component.translatable("slate.settings.dev_pencil.tip"))
      );
      devSec.flow.skip(2);
      int bw = (devSec.rowW - 6) / 2;
      SlateButton folder = new SlateButton(
            0, 0, bw, Component.translatable("slate.settings.open_config_folder"), () -> Util.getPlatform().openPath(JsonConfig.dir())
         )
         .icon(Icon.FOLDER);
      devSec.row(folder);
      devSec.card
         .add(
            new SlateButton(0, 0, bw, Component.translatable("slate.settings.reset"), this::confirmReset).variant(SlateButton.Variant.DANGER).icon(Icon.UNDO),
            10 + bw + 6,
            folder.getY()
         );
      this.panel.add(devSec.finish(), 0, y);
      y += devSec.card.getHeight();
      this.panel.setContentHeight(y);
   }

   private void switchRow(CoreSettingsScreen.Section s, String key, boolean value, Consumer<Boolean> onChange) {
      s.row(new SlateToggle(0, 0, s.rowW, Component.translatable("slate.setup." + key), value, onChange));
      s.row(new SlateLabel(0, 0, s.rowW, Component.translatable("slate.setup." + key + ".desc")).style(SlateLabel.Style.MUTED).wrap(true));
      s.flow.skip(4);
   }

   private void confirmReset() {
      SlateModal.confirmDanger(
         Component.translatable("slate.settings.reset.title"),
         Component.translatable("slate.settings.reset.body"),
         Component.translatable("slate.settings.reset"),
         () -> {
            Slate.configFile().reset();
            Theme.reload();
            Reskin.invalidate();
            this.rebuildWidgets();
         }
      );
   }

   private void save(Consumer<CoreConfig> edit) {
      Slate.configFile().update(edit);
      Theme.reload();
   }

   private final class Section {
      final SlateCard card;
      final Flow flow;
      final int rowW;

      Section(final int width, final Component title) {
         this.card = new SlateCard(0, 0, width, 40).flat();
         this.rowW = width - 20;
         this.flow = Flow.column(10, 10, 6);
         if (title != null) {
            this.row(new SlateLabel(0, 0, this.rowW, title).style(SlateLabel.Style.TITLE));
            this.flow.skip(2);
         }
      }

      <T extends AbstractWidget> T row(T w) {
         this.flow.place(w);
         this.card.add(w, w.getX(), w.getY());
         return w;
      }

      SlateCard finish() {
         this.card.setHeight(this.flow.maxY() + 10);
         return this.card;
      }
   }
}
