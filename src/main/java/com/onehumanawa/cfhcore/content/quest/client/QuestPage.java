package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPRoot;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.Projection;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Goal;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;
import com.onehumanawa.cfhcore.content.quest.QuestLedger.View;
import com.onehumanawa.cfhcore.content.quest.client.QuestDropdown.Choice;

abstract class QuestPage extends Screen implements DSPRoot {
	static final int TEXT = OrbitalStyle.TEXT;
	static final int DIM = OrbitalStyle.MUTED;
	static final int BLUE = OrbitalStyle.SIGNAL;
	static final int GOLD = OrbitalStyle.AMBER;
	static final int MINT = 0xFF7EEAC2;
	static final int RED = OrbitalStyle.ERROR;
	static final int BASE = 0xFF071522;
	final Screen parent;
	int left, top, right, bottom, span;
	private String notice = "";
	private long until;
	private int tone;

	QuestPage(Screen parent, String name) {
		super(t(name));
		this.parent = parent;
	}

	static Component t(String key, Object... args) {
		return Component.translatable("cfhcore.quests." + key, args);
	}

	static Component chapterName(String id) {
		var entry = QuestClient.book.chapter(id);
		return label(entry == null ? id : entry.title());
	}

	static Component label(String value) {
		return value.startsWith("@") ? t(value.substring(1)) : Component.literal(value);
	}

	static ItemStack icon(String key) {
		var id = ResourceLocation.tryParse(key);
		return id == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.get(id).getDefaultInstance();
	}

	static String kind(Kind type) {
		return "kind." + type.name().toLowerCase(Locale.ROOT);
	}

	static Component target(Goal goal) {
		var id = ResourceLocation.tryParse(goal.target());
		if (id == null) {
			return Component.literal(goal.target());
		}
		return switch (goal.type()) {
			case HAVE, CRAFT, SUBMIT -> icon(goal.target()).getHoverName();
			case BREAK -> BuiltInRegistries.BLOCK.get(id).getName();
			case KILL -> BuiltInRegistries.ENTITY_TYPE.get(id).getDescription();
			case SIGNAL -> Component.translatableWithFallback(id.toLanguageKey("signal").replace('/', '.'), goal.target());
			default -> Component.literal(goal.target());
		};
	}

	static View view() {
		return QuestClient.view;
	}

	@Override
	public DSPButton.Skin cfhcore$skin(AbstractWidget widget) {
		return DSPButton.Skin.GLASS;
	}

	void bounds(int maxWidth, int maxHeight) {
		span = Math.min(width - 12, maxWidth);
		left = (width - span) / 2;
		right = left + span;
		top = Math.max(6, (height - maxHeight) / 2);
		bottom = height - top;
	}

	Button button(int x, int y, int w, Component text, Runnable action) {
		var widget = Button.builder(text, b -> action.run()).bounds(x, y, w, 18).build();
		if (font.width(text) > w - 8) {
			widget.setTooltip(Tooltip.create(text));
		}
		return addRenderableWidget(widget);
	}

	Button button(int x, int y, int w, String key, Runnable action) {
		return button(x, y, w, t(key), action);
	}

	EditBox input(int x, int y, int w, String hint, String value, int max, Consumer<String> change) {
		var box = addRenderableWidget(new EditBox(font, x, y, w, 18, t(hint)));
		box.setMaxLength(max);
		box.setHint(t(hint));
		box.setValue(value);
		box.setResponder(change);
		return box;
	}

	void pick(int x, int y, int w, String key, List<Choice> options, Consumer<Choice> accept) {
		if (options.isEmpty()) {
			notice("none", DIM);
			return;
		}
		minecraft.setScreen(new QuestDropdown(this, x, y + 18, w, t(key), options, accept));
	}

	void targets(int x, int y, int w, Kind type, Consumer<String> change) {
		if (type.item()) {
			items(x, y, change);
			return;
		}
		List<Choice> choices = new ArrayList<>();
		if (type == Kind.BREAK) {
			for (var block : BuiltInRegistries.BLOCK) {
				choices.add(new Choice(block.getName(), BuiltInRegistries.BLOCK.getKey(block).toString(),
					choices.size(), block.asItem().getDefaultInstance()));
			}
		} else if (type == Kind.KILL) {
			for (var entity : BuiltInRegistries.ENTITY_TYPE) {
				choices.add(new Choice(entity.getDescription(), BuiltInRegistries.ENTITY_TYPE.getKey(entity).toString(), choices.size()));
			}
		} else if (minecraft.getConnection() != null) {
			for (var dimension : minecraft.getConnection().levels()) {
				String value = dimension.location().toString();
				choices.add(new Choice(Component.literal(value), value, choices.size()));
			}
		}
		pick(x, y, w, "target", choices, choice -> change.accept(choice.searchKey()));
	}

	void items(int x, int y, Consumer<String> accept) {
		var options = new ArrayList<Choice>();
		for (var item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR) {
				continue;
			}
			var stack = item.getDefaultInstance();
			options.add(new Choice(stack.getHoverName(), BuiltInRegistries.ITEM.getKey(item).toString(), options.size(), stack));
		}
		pick(x, y, 240, "items", options, choice -> accept.accept(choice.searchKey()));
	}

	void confirm(Component question, Component detail, Runnable onYes) {
		String revision = QuestClient.revision;
		String scope = view().scope();
		minecraft.setScreen(new ConfirmScreen(answer -> {
			minecraft.setScreen(this);
			if (answer) {
				if (revision.equals(QuestClient.revision) && scope.equals(view().scope())) {
					onYes.run();
				} else {
					notice("error.stale", RED);
				}
			}
		}, question, detail));
	}

	void notice(String key, int color) {
		notice = key;
		tone = color;
		until = System.currentTimeMillis() + 4200;
	}

	void update(String action, String message, boolean refresh) {
		if (action.equals("error")) {
			notice("error." + message, RED);
		} else if (action.equals("saved")) {
			notice("saved", MINT);
		} else if (action.equals("ok") && (message.equals("invite") || message.equals("claim") || message.equals("collect"))) {
			notice("ok." + (message.equals("collect") ? "claim" : message), MINT);
		}
	}

	String trim(Component text, int w) {
		return font.width(text) <= w ? text.getString() : font.plainSubstrByWidth(text.getString(), Math.max(0, w - 7)) + "..";
	}

	void line(GuiGraphics g, Component text, int x, int y, int w, int color) {
		g.drawString(font, trim(text, w), x, y, color, false);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
		super.renderBackground(g, mx, my, partial);
		var light = OrbitalGeometry.widget(g, 0);
		Projection.backdrop(light, width, height, true);
		Projection.panel(light, left, top, span, bottom - top);
		light.beam(left + 6, top + 29, span - 12, 1, BLUE);
		light.finish();
		paint(g, mx, my);
	}

	abstract void paint(GuiGraphics g, int mx, int my);

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		super.render(g, mx, my, partial);
		if (!notice.isEmpty() && System.currentTimeMillis() < until) {
			var rows = font.split(t(notice), span - 36);
			int y = bottom - 28 - rows.size() * 11;
			g.pose().pushPose();
			g.pose().translate(0, 0, 240);
			var light = OrbitalGeometry.widget(g, 0);
			Projection.panel(light, left + 9, y - 5, span - 18, bottom - y - 20);
			light.beam(left + 12, y - 4, span - 24, 1, tone);
			light.finish();
			for (var row : rows) {
				g.drawString(font, row, left + 16, y, tone, false);
				y += 11;
			}
			g.pose().popPose();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
