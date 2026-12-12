package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.google.gson.JsonPrimitive;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.CFHAllBlocks;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.RecipeDraft.Field;

/** One modal transaction for a slot or the process parameters. No partial updates on cancel or bad numbers. */
final class RecipeEditScreen extends Screen {
	private final RecipeWorkbenchScreen parent;
	private final RecipeDraft draft;
	private final Field field;
	private final Consumer<Runnable> commit;
	private final Map<String, String> values = new LinkedHashMap<>();
	private final Map<String, List<String>> cycles = new LinkedHashMap<>();
	private int x, y, w, h;
	private Component error;

	RecipeEditScreen(RecipeWorkbenchScreen parent, RecipeDraft draft, Field field, Consumer<Runnable> commit) {
		super(text(field == null ? "settings" : "edit_slot"));
		this.parent = parent;
		this.draft = draft;
		this.field = field;
		this.commit = commit;
		if (field == null) {
			parameters();
		} else {
			values.put("id", field.item() == null ? "" : field.item());
			if (field.quantity() != null) {
				values.put(field.quantity(), field.number(field.quantity(), "1"));
			}
			if (chance(draft, field)) {
				String value = field.number("chance", "1");
				if (draft.serializer().equals("create:sequenced_assembly")) {
					values.put("weight", value);
				} else {
					values.put("percent", percent(value));
				}
			}
		}
	}

	private static Component text(String key, Object... args) {
		return RecipeWorkbenchScreen.text(key, args);
	}

	static boolean chance(RecipeDraft draft, Field field) {
		return draft.serializer().startsWith("create:") && field.index() >= 0 && "count".equals(field.quantity());
	}

	static String percent(String value) {
		try {
			BigDecimal percent = new BigDecimal(value).scaleByPowerOfTen(2).stripTrailingZeros();
			return percent.scale() < -6 || percent.scale() > 12 ? percent.toString() : percent.toPlainString();
		} catch (ArithmeticException | NumberFormatException ex) {
			return value;
		}
	}

	static int chanceWidth(String value, int width) {
		try {
			return Math.clamp(Math.round(Float.parseFloat(value) * width), 0, width);
		} catch (NumberFormatException ex) {
			return 0;
		}
	}

	private void parameters() {
		switch (draft.serializer()) {
			case "create:mixing", "create:compacting", "create:basin" -> {
				cycles.put("heat_requirement", List.of("none", "heated", "superheated"));
				add("heat_requirement", "none");
				add("processing_time", "0");
			}
			case "create:milling", "create:crushing", "create:cutting" -> add("processing_time", "0");
			case "create:sequenced_assembly" -> add("loops", "5");
			case "create:mechanical_crafting" -> {
				values.put("size", Integer.toString(draft.side()));
				toggle("accept_mirrored", false);
			}
			case "create:deploying", "create:item_application" -> toggle("keep_held_item", false);
			case "minecraft:crafting_shaped" -> toggle("show_notification", true);
			case "minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking",
					"farmersdelight:cooking" -> {
				String time = switch (draft.serializer()) {
					case "minecraft:blasting", "minecraft:smoking" -> "100";
					case "minecraft:campfire_cooking" -> "600";
					default -> "200";
				};
				add("cookingtime", time);
				add("experience", "0");
			}
			default -> { }
		}
		if (draft.serializer().startsWith("minecraft:") || draft.json().has("group")) {
			add("group", "");
		}
	}

	private void toggle(String key, boolean fallback) {
		cycles.put(key, List.of("false", "true"));
		add(key, Boolean.toString(fallback));
	}

	private void add(String key, String fallback) {
		values.put(key, draft.json().get(key) instanceof JsonPrimitive value ? value.getAsString() : fallback);
	}

	boolean available() {
		return !values.isEmpty();
	}

	@Override
	protected void init() {
		w = Math.min(310, width - 16);
		h = 76 + values.size() * 24;
		x = (width - w) / 2;
		y = (height - h) / 2;
		int row = y + 26;
		int left = x + 114;
		for (String key : values.keySet()) {
			int span = w - 124;
			if (cycles.containsKey(key)) {
				List<String> options = cycles.get(key);
				addRenderableWidget(Button.builder(text(values.get(key)), button -> {
					int next = (options.indexOf(values.get(key)) + 1) % options.size();
					values.put(key, options.get(next));
					button.setMessage(text(options.get(next)));
				}).bounds(left, row, span, 18).build());
			} else {
				boolean id = key.equals("id");
				var box = addRenderableWidget(new EditBox(font, left, row, span - (id ? 26 : 0), 18, label(key)));
				box.setMaxLength(Math.max(256, values.get(key).length()));
				box.setValue(values.get(key));
				box.setResponder(value -> values.put(key, value));
				if (id) {
					setInitialFocus(box);
					addRenderableWidget(Button.builder(Component.literal("..."), b ->
						minecraft.setScreen(new WorkbenchDropdown(this, x, y + 45, w, text("materials"),
							WorkbenchCatalog.materials(field), choice -> {
								values.put(key, choice.searchKey());
								rebuildWidgets();
							})))
						.bounds(x + w - 34, row, 24, 18).build());
				}
			}
			row += 24;
		}
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
			.bounds(x + 10, y + h - 27, w / 2 - 12, 18).build());
		addRenderableWidget(Button.builder(text("apply"), b -> apply())
			.bounds(x + w / 2 + 2, y + h - 27, w / 2 - 12, 18).build());
	}

	private Component label(String key) {
		if (key.equals("id")) {
			String base = field.fluid() ? "fluid" : "item";
			return text(field.canTag() ? base + "_tag" : base);
		}
		return text(key);
	}

	private void apply() {
		List<Runnable> edits = new ArrayList<>();
		for (var entry : values.entrySet()) {
			String key = entry.getKey();
			String value = entry.getValue().trim();
			if (key.equals("id")) {
				String id = WorkbenchCatalog.normalize(value, field);
				if (id == null) {
					error = text(field.fluid() ? "invalid_fluid" : "invalid_item");
					return;
				}
				edits.add(() -> draft.assign(field, id));
			} else if (key.equals("group")) {
				edits.add(() -> draft.json().addProperty(key, value));
			} else if (cycles.containsKey(key)) {
				if (key.equals("heat_requirement")) {
					edits.add(() -> draft.json().addProperty(key, value));
				} else {
					edits.add(() -> draft.json().addProperty(key, Boolean.parseBoolean(value)));
				}
			} else {
				try {
					Number number = number(key, value);
					if (key.equals("size")) {
						RecipeDraft trial = new RecipeDraft(draft.json());
						if (number.intValue() != draft.side() && !trial.resize(number.intValue())) {
							error = text("resize_blocked");
							return;
						}
						edits.add(() -> draft.resize(number.intValue()));
					} else if (field == null) {
						edits.add(() -> draft.json().addProperty(key, number));
					} else {
						String property = key.equals("percent") || key.equals("weight") ? "chance" : key;
						edits.add(() -> field.setNumber(property, number));
					}
				} catch (IllegalArgumentException ex) {
					error = text("invalid_number", label(key));
					return;
				}
			}
		}
		commit.accept(() -> edits.forEach(Runnable::run));
		onClose();
	}

	static Number number(String key, String value) {
		if (key.equals("experience") || key.equals("weight") || key.equals("percent")) {
			double decimal = Double.parseDouble(value);
			float f = (float) (key.equals("percent") ? decimal / 100 : decimal);
			if (!Float.isFinite(f) || decimal < 0 || (f == 0 && !key.equals("experience"))
					|| (key.equals("percent") && decimal > 100)) {
				throw new IllegalArgumentException(key);
			}
			return f;
		}
		int n = Integer.parseInt(value);
		int min = key.equals("processing_time") ? 0 : key.equals("size") ? 3 : 1;
		int max = key.equals("count") ? 99 : key.equals("size") ? 9 : Integer.MAX_VALUE;
		if (n < min || n > max) {
			throw new IllegalArgumentException(key);
		}
		return n;
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (key == GLFW.GLFW_KEY_ENTER && getFocused() instanceof EditBox) {
			apply();
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mx, int my, float tick) {
		super.renderBackground(graphics, mx, my, tick);
		OrbitalStyle.panel(graphics, x, y, w, h);
		graphics.drawString(font, title, x + 10, y + 9, OrbitalStyle.SIGNAL, false);
		int row = y + 31;
		for (String key : values.keySet()) {
			boolean burner = key.equals("heat_requirement") && !"none".equals(values.get(key));
			if (burner) {
				graphics.renderItem(CFHAllBlocks.BURNER.asStack(), x + 94, row - 4);
			}
			graphics.drawString(font, font.plainSubstrByWidth(label(key).getString(), burner ? 81 : 102), x + 10, row,
				OrbitalStyle.TEXT, false);
			row += 24;
		}
		if (error != null) {
			graphics.drawCenteredString(font, error, width / 2, y + h - 42, OrbitalStyle.ERROR);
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
