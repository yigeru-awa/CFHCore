package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

import com.google.gson.JsonParser;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.CategoryPreviewScreen;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCatalog;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCategory;
import com.onehumanawa.cfhcore.net.RecipeWorkbenchNetwork;

/** Client-thread editor. The type, serializer and viewer category selectors are independent registries. */
public final class RecipeWorkbenchScreen extends Screen {
	private static final int TARGET_WIDTH = 280;
	private static final int TARGET_HEIGHT = 209;
	private static final int PAGE = 12;
	private List<ResourceLocation> types = List.of();
	private List<ResourceLocation> serializers = List.of();
	private ResourceLocation type, serializer, draftType;
	private ViewerCategory category;
	private List<ViewerCategory> categories = List.of();
	private int revision = -1;
	private int viewerPoll;
	private int selected;
	private RecipeDraft draft;
	private List<RecipeDraft.Field> fields = List.of();
	private final List<Rect2i> targets = new ArrayList<>();
	private final List<Integer> targetFields = new ArrayList<>();
	private EditBox item, path;
	private Component status = Component.empty();
	private boolean failed;
	private int x, y, panelWidth, panelHeight, slotStep, slotTop, footer;

	public RecipeWorkbenchScreen() {
		super(text("title"));
	}

	static Component text(String suffix, Object... args) {
		return Component.translatable("cfhcore.workbench.editor." + suffix, args);
	}

	@Override
	protected void init() {
		// Give the viewer a contiguous ingredient column area before attempting a symmetric layout.
		panelWidth = Math.min(TARGET_WIDTH, Math.max(Math.min(168, width - 12), width - 112));
		panelHeight = Math.min(TARGET_HEIGHT, height - 8);
		int spare = width - panelWidth;
		x = spare >= 208 ? spare / 2 : Math.max(6, spare - 106);
		y = (height - panelHeight) / 2;
		footer = panelHeight - 37;
		slotTop = 79;
		slotStep = Math.min(19, Math.max(5, (footer - slotTop - 2) / 3));
		if (types.isEmpty()) {
			types = RecipeDefinitions.types();
			type = ResourceLocation.withDefaultNamespace("crafting");
			refreshSerializers();
			newDraft();
		}
		refreshViewers();
		int controls = panelWidth - 16;
		button(8, 20, controls, dropdown(text("type", type)), () -> chooseIds("type_picker", 37, types, index -> {
			type = types.get(index);
			refreshSerializers();
		}));
		button(8, 39, controls - 48, dropdown(text("serializer", serializer)), () ->
			chooseIds("serializer_picker", 56, serializers, index -> serializer = serializers.get(index)));
		button(panelWidth - 53, 39, 45, text("new"), () -> {
			newDraft();
			rebuildWidgets();
		});
		Component categoryLabel = category == null ? text(ViewerCatalog.sources().isEmpty() ? "viewer_missing"
			: categories.isEmpty() ? "category_empty" : "category_picker") : categoryLabel(category);
		button(8, 58, controls - 54, dropdown(categoryLabel), this::chooseCategory).active = !categories.isEmpty();
		button(panelWidth - 59, 58, 51, text("preview"), () -> CategoryPreviewScreen.open(this, category))
			.active = category != null;
		layoutSlots();
		int detail = 15 + 4 * slotStep;
		int detailWidth = panelWidth - detail - 8;
		button(detail, slotTop + 11, 16, Component.literal("<"), () -> select(selected - 1)).active = fields.size() > 1;
		button(detail + 18, slotTop + 11, 16, Component.literal(">"), () -> select(selected + 1)).active = fields.size() > 1;
		if (detailWidth > 74) {
			button(detail + 36, slotTop + 11, detailWidth - 36, text("clear"), this::clear).active = editable();
		}
		if (slotTop + 46 < footer && detailWidth >= 76) {
			int applyWidth = Math.min(40, detailWidth / 3);
			item = box(detail, slotTop + 30, detailWidth - applyWidth - 3, "item", item == null ? "" : item.getValue());
			button(panelWidth - 8 - applyWidth, slotTop + 29, applyWidth, text("apply"), this::apply).active = editable();
		} else {
			item = null;
		}
		path = box(8, footer + 1, panelWidth - 102, "path", path == null ? "" : path.getValue());
		button(panelWidth - 91, footer, 38, text("json"), () ->
			minecraft.setScreen(new WorkbenchJsonScreen(this, draft.json().toString(), this::replaceJson)));
		button(panelWidth - 50, footer, 42, text("save"), this::save);
	}

	private void refreshSerializers() {
		serializers = RecipeDefinitions.serializers(type);
		serializer = serializers.getFirst();
	}

	private void refreshViewers() {
		revision = ViewerCatalog.revision();
		categories = ViewerCatalog.categories();
		if (category != null) {
			ViewerCategory previous = category;
			category = categories.stream().filter(entry -> entry.id().equals(previous.id())
				&& entry.source().equals(previous.source())).findFirst().orElse(null);
		}
	}

	@Override
	public void tick() {
		if (revision != ViewerCatalog.revision()) {
			rebuildWidgets();
		} else if (++viewerPoll % 40 == 0 && ViewerCatalog.sources().stream()
				.anyMatch(source -> categories.stream().noneMatch(entry -> entry.source().equals(source)))) {
			// A provider can announce itself before its runtime publishes the declared categories.
			int before = categories.size();
			refreshViewers();
			if (before != categories.size()) {
				rebuildWidgets();
			}
		}
	}

	private void chooseIds(String key, int dy, List<ResourceLocation> ids, IntConsumer select) {
		List<WorkbenchDropdown.Choice> choices = IntStream.range(0, ids.size()).mapToObj(index -> {
			String id = ids.get(index).toString();
			return new WorkbenchDropdown.Choice(Component.literal(id), id, index);
		}).toList();
		minecraft.setScreen(new WorkbenchDropdown(this, x + 8, y + dy, panelWidth - 16, text(key), choices,
			choice -> select.accept(choice.index())));
	}

	private void chooseCategory() {
		refreshViewers();
		List<ViewerCategory> current = categories;
		List<WorkbenchDropdown.Choice> choices = IntStream.range(0, current.size()).mapToObj(index -> {
			ViewerCategory entry = current.get(index);
			return new WorkbenchDropdown.Choice(categoryLabel(entry), entry.id() + " " + entry.definition(), index);
		}).toList();
		minecraft.setScreen(new WorkbenchDropdown(this, x + 8, y + 75, panelWidth - 16, text("category_picker"), choices,
			choice -> category = current.get(choice.index())));
	}

	private static Component categoryLabel(ViewerCategory entry) {
		return Component.literal(entry.source() + " / ").append(entry.title());
	}

	private static Component dropdown(Component name) {
		return Component.empty().append(name).append("  v");
	}

	private Button button(int dx, int dy, int w, Component label, Runnable action) {
		Component visibleLabel = Component.literal(font.plainSubstrByWidth(label.getString(), Math.max(0, w - 6)));
		if (visibleLabel.getString().length() < label.getString().length() && label.getString().endsWith("  v")) {
			visibleLabel = Component.literal(font.plainSubstrByWidth(label.getString(), Math.max(0, w - 18)) + "  v");
		}
		Button button = Button.builder(visibleLabel, b -> action.run()).bounds(x + dx, y + dy, w, 17).build();
		button.setTooltip(Tooltip.create(label));
		return addRenderableWidget(button);
	}

	private EditBox box(int dx, int dy, int w, String key, String value) {
		EditBox box = new EditBox(font, x + dx, y + dy, w, 15, text(key));
		box.setMaxLength(256);
		box.setHint(text(key));
		box.setValue(value);
		return addRenderableWidget(box);
	}

	private void newDraft() {
		draftType = type;
		draft = new RecipeDraft(RecipeDefinitions.blank(serializer));
		fields = draft.fields();
		selected = 0;
		status = Component.empty();
	}

	private boolean replaceJson(String json) {
		try {
			var object = JsonParser.parseString(json).getAsJsonObject();
			ResourceLocation id = ResourceLocation.parse(object.get("type").getAsString());
			if (!BuiltInRegistries.RECIPE_SERIALIZER.containsKey(id)) {
				return false;
			}
			RecipeDraft next = new RecipeDraft(object);
			fields = next.fields();
			draft = next;
			serializer = id;
			draftType = type;
			selected = 0;
			status = Component.empty();
			return true;
		} catch (RuntimeException ex) {
			return false;
		}
	}

	private boolean editable() {
		return !fields.isEmpty() && !fields.get(selected).readOnly();
	}

	private void clear() {
		if (editable() && draft.put(fields.get(selected), null)) {
			changed();
		}
	}

	private void layoutSlots() {
		targets.clear();
		targetFields.clear();
		int start = selected / PAGE * PAGE;
		for (int i = start; i < Math.min(start + PAGE, fields.size()); i++) {
			if (!fields.get(i).readOnly()) {
				targetFields.add(i);
				targets.add(slot(i));
			}
		}
	}

	private Rect2i slot(int index) {
		int local = index % PAGE;
		boolean grid = draft.vanillaGrid() && index < PAGE;
		int col = grid ? (local < 9 ? local % 3 : 3) : local % 4;
		int row = grid ? (local < 9 ? local / 3 : (local - 8) % 3) : local / 4;
		return new Rect2i(x + 8 + col * slotStep, y + slotTop + row * slotStep, slotStep - 1, slotStep - 1);
	}

	public Rect2i panelBounds() {
		return new Rect2i(x, y, panelWidth, panelHeight);
	}

	public List<Rect2i> ghostSlots() {
		return List.copyOf(targets);
	}

	public boolean acceptGhost(int index, ItemStack stack) {
		if (index < 0 || index >= targetFields.size() || stack.isEmpty()) {
			return false;
		}
		int field = targetFields.get(index);
		if (!draft.put(fields.get(field), BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
			return false;
		}
		selected = field;
		changed();
		return true;
	}

	private void changed() {
		status = Component.empty();
		fields = draft.fields();
		rebuildWidgets();
	}

	private void apply() {
		ResourceLocation id = ResourceLocation.tryParse(item.getValue().trim());
		if (id == null || BuiltInRegistries.ITEM.getOptional(id).filter(i -> i != Items.AIR).isEmpty()) {
			saveResult(false, text("invalid_item"));
		} else if (draft.put(fields.get(selected), id)) {
			changed();
		}
	}

	private void select(int index) {
		selected = Math.floorMod(index, fields.size());
		rebuildWidgets();
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 || button == 1) {
			int start = selected / PAGE * PAGE;
			for (int i = start; i < Math.min(start + PAGE, fields.size()); i++) {
				if (slot(i).contains((int) mx, (int) my)) {
					select(i);
					if (button == 1) {
						clear();
					}
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	private void save() {
		String suffix = path.getValue().trim();
		ResourceLocation id = ResourceLocation.tryParse("cfhcore:workbench/" + suffix);
		if (suffix.isEmpty() || id == null) {
			saveResult(false, text("invalid_path"));
			return;
		}
		try {
			RecipeWorkbenchNetwork.save(draftType, id, draft.json().toString());
			saveResult(true, text("saving"));
		} catch (IllegalArgumentException ex) {
			saveResult(false, text("limit"));
		}
	}

	public void saveResult(boolean success, Component message) {
		failed = !success;
		status = message;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mx, int my, float tick) {
		super.renderBackground(graphics, mx, my, tick);
		OrbitalStyle.panel(graphics, x, y, panelWidth, panelHeight);
		graphics.drawString(font, title, x + 8, y + 7, OrbitalStyle.TEXT, false);
		String sources = String.join(" / ", ViewerCatalog.sources());
		int sourceWidth = font.width(sources);
		if (sourceWidth > 0 && font.width(title) + sourceWidth + 24 < panelWidth) {
			graphics.drawString(font, sources, x + panelWidth - 8 - sourceWidth, y + 7, OrbitalStyle.MUTED, false);
		}
		int start = selected / PAGE * PAGE;
		for (int i = start; i < Math.min(start + PAGE, fields.size()); i++) {
			Rect2i rect = slot(i);
			int sx = rect.getX(), sy = rect.getY(), size = rect.getWidth();
			graphics.fill(sx, sy, sx + size, sy + size, i == selected ? OrbitalStyle.AMBER : OrbitalStyle.LINE);
			graphics.fill(sx + 1, sy + 1, sx + size - 1, sy + size - 1, OrbitalStyle.INSET);
			String value = fields.get(i).item();
			ResourceLocation id = value == null ? null : ResourceLocation.tryParse(value);
			if (id != null) {
				BuiltInRegistries.ITEM.getOptional(id).ifPresent(it -> drawSlotItem(graphics, it.getDefaultInstance(), rect));
			} else if (value != null || fields.get(i).readOnly()) {
				graphics.drawString(font, value == null ? "-" : "#", sx + 4, sy + 4, OrbitalStyle.MUTED, false);
			}
		}
		int detail = 15 + 4 * slotStep;
		if (!fields.isEmpty()) {
			var field = fields.get(selected);
			String label = field.label() + ": " + (field.item() == null ? "-" : field.item());
			graphics.drawString(font, font.plainSubstrByWidth(label, panelWidth - detail - 8),
				x + detail, y + slotTop, OrbitalStyle.MUTED, false);
		} else {
			graphics.drawWordWrap(font, text("json_required"), x + 8, y + slotTop + 3, panelWidth - 16, OrbitalStyle.MUTED);
		}
		Component message = status.getString().isEmpty()
			? text("draft", draftType, draft.json().get("type").getAsString()) : status;
		graphics.enableScissor(x + 8, y + footer + 20, x + panelWidth - 8, y + panelHeight - 2);
		graphics.drawWordWrap(font, message, x + 8, y + footer + 21, panelWidth - 16,
			failed && message == status ? OrbitalStyle.ERROR : OrbitalStyle.MUTED);
		graphics.disableScissor();
	}

	private static void drawSlotItem(GuiGraphics graphics, ItemStack item, Rect2i rect) {
		float scale = Math.min(1, (rect.getWidth() - 2) / 16F);
		graphics.pose().pushPose();
		graphics.pose().translate(rect.getX() + 1, rect.getY() + 1, 0);
		graphics.pose().scale(scale, scale, 1);
		graphics.renderItem(item, 0, 0);
		graphics.pose().popPose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
