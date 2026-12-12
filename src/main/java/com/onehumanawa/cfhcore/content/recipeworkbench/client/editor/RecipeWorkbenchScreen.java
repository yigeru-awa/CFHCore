package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.lwjgl.glfw.GLFW;

import com.mojang.serialization.JsonOps;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.DraftHistory.State;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.RecipeDraft.Field;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.RecipeDraft.Operation;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.RecipeDraft.Role;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.WorkbenchDropdown.Choice;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.CategoryPreviewScreen;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCatalog;
import com.onehumanawa.cfhcore.content.recipeworkbench.storage.RecipeChecks;
import com.onehumanawa.cfhcore.net.RecipeWorkbenchNetwork;

/** Operator workbench. Only an explicit save sends an edit. All other actions work on local, undoable copies. */
public final class RecipeWorkbenchScreen extends Screen {
	private final DraftHistory history = new DraftHistory();
	private RecipeDraft draft = new RecipeDraft(RecipeDefinitions.blank(
		ResourceLocation.withDefaultNamespace("crafting_shaped")));
	private ResourceLocation type = ResourceLocation.withDefaultNamespace("crafting");
	private int selected;
	private String path = "";
	private State baseline = snapshot();
	private List<Field> fields = List.of();
	private RecipeCanvas canvas;
	private int x, y, w, h, split, body, footer;
	private Component status;
	private boolean failed, dirty, saving;
	private ResourceLocation pending;
	private int waitTicks;

	public RecipeWorkbenchScreen() {
		super(text("title"));
	}

	static Component text(String key, Object... args) {
		return Component.translatable("cfhcore.workbench.editor." + key, args);
	}

	@Override
	protected void init() {
		w = Math.min(432, Math.min(width - 10, Math.max(282, width - 108)));
		h = Math.min(292, height - 8);
		x = width - w >= 216 ? (width - w) / 2 : Math.max(5, width - w - 103);
		y = (height - h) / 2;
		body = 49;
		footer = h - 38;
		split = w * 55 / 100;
		fields = draft.fields();
		selected = Math.clamp(selected, 0, Math.max(0, fields.size() - 1));
		dirty = !baseline.json().equals(draft.json());
		canvas = new RecipeCanvas(x + 7, y + body, split - 10, footer - body - 5, draft.side(), fields, selected);
		int bw = Math.min(52, (w - 115) / 4);
		int tools = w - 7 - 4 * bw;
		button(tools, 6, bw - 2, "new", this::newRecipe);
		button(tools + bw, 6, bw - 2, "open", this::browse);
		button(tools + bw * 2, 6, bw - 2, "undo", () -> travel(false)).active = history.canUndo();
		button(tools + bw * 3, 6, bw, "redo", () -> travel(true)).active = history.canRedo();
		RecipeEditScreen settings = new RecipeEditScreen(this, draft, null, this::edit);
		if (AssemblySteps.supported(draft.json())) {
			button(w - 186, 27, 51, "steps", this::steps);
		}
		button(w - 132, 27, 58, "settings", () -> minecraft.setScreen(settings)).active = settings.available();
		button(w - 71, 27, 64, "examples", this::examples);
		canvasButtons();
		if (!fields.isEmpty()) {
			inspector();
		}
		EditBox name = addRenderableWidget(new EditBox(font, x + 7, y + footer, w - 151, 17, text("path")));
		name.setMaxLength(238);
		name.setHint(text("path"));
		name.setTooltip(Tooltip.create(text("path_hint")));
		name.setValue(path);
		name.setResponder(value -> path = value);
		button(w - 141, footer, 37, "json", () ->
			minecraft.setScreen(new WorkbenchJsonScreen(this, draft.json().toString(), this::replaceJson)));
		button(w - 101, footer, 44, "check", this::validate);
		button(w - 54, footer, 47, "save", this::save);
		if (busy()) {
			for (var child : children()) {
				if (child instanceof AbstractWidget widget) {
					widget.active = false;
				}
			}
		}
	}

	private Button button(int left, int top, int width, String key, Runnable action) {
		return button(left, top, width, text(key), text(key), action);
	}

	private Button button(int left, int top, int width, Component name, Component hint, Runnable action) {
		var button = Button.builder(name, b -> action.run()).bounds(x + left, y + top, width, 17).build();
		button.setTooltip(Tooltip.create(hint));
		return addRenderableWidget(button);
	}

	private void canvasButtons() {
		int bottom = footer - 28;
		int bw = (split - 26) / 2;
		if (draft.side() > 0) {
			button(12, bottom, bw, "rotate", () -> edit(() -> draft.transform(true)));
			button(split - 8 - bw, bottom, bw, "mirror", () -> edit(() -> draft.transform(false)));
		} else if (canvas.pages() > 1) {
			button(12, bottom, 20, Component.literal("<"), text("prev_page"), () -> select(canvas.flip(-1)));
			button(split - 28, bottom, 20, Component.literal(">"), text("next_page"), () -> select(canvas.flip(1)));
		} else if (canAdd(Role.INPUT) || canAdd(Role.OUTPUT)) {
			button(12, bottom, bw, "add_input", () -> add(Role.INPUT)).active = canAdd(Role.INPUT);
			button(split - 8 - bw, bottom, bw, "add_output", () -> add(Role.OUTPUT)).active = canAdd(Role.OUTPUT);
		}
	}

	private boolean canAdd(Role role) {
		return draft.canAdd(role, false) || draft.canAdd(role, true);
	}

	private void inspector() {
		int left = split + 9;
		int span = w - left - 13;
		int row = footer - 28;
		int half = (span - 2) / 2;
		Field field = fields.get(selected);
		button(left, row - 20, half, "pick", this::pick).active = !field.readOnly();
		button(left + half + 2, row - 20, half, "edit", this::editSlot).active = !field.readOnly();
		if (field.index() >= 0 || canvas.pages() > 1) {
			button(left, row, half, "actions", this::actions);
			button(left + half + 2, row, half, "clear", this::clear).active = !field.readOnly();
		} else {
			button(left, row, span, "clear", this::clear).active = !field.readOnly();
		}
		if (field.quantity() != null) {
			button(left, row - 42, 17, Component.literal("-"), text("decrease"), () -> adjust(-1));
			button(left + span - 17, row - 42, 17, Component.literal("+"), text("increase"), () -> adjust(1));
		}
	}

	private void choose(String key, List<Choice> options, Consumer<Choice> action) {
		minecraft.setScreen(new WorkbenchDropdown(this, x, y + 24, w, text(key), options, action));
	}

	private void ids(String key, List<ResourceLocation> ids, Consumer<ResourceLocation> pick) {
		List<Choice> choices = new ArrayList<>();
		for (var id : ids) {
			choices.add(new Choice(RecipeDefinitions.label(id), id.toString(), choices.size()));
		}
		choose(key, choices, choice -> pick.accept(ids.get(choice.index())));
	}

	private void newRecipe() {
		ids("type_picker", RecipeDefinitions.types(), nextType ->
			ids("serializer_picker", RecipeDefinitions.serializers(nextType), serializer -> {
				edit(() -> {
					type = nextType;
					selected = 0;
					path = "";
					draft = new RecipeDraft(RecipeDefinitions.blank(serializer));
				});
				baseline = snapshot();
				dirty = false;
			}));
	}

	private void examples() {
		var categories = ViewerCatalog.categories();
		if (categories.isEmpty()) {
			message(false, text(ViewerCatalog.sources().isEmpty() ? "viewer_missing" : "category_empty"));
			return;
		}
		List<Choice> choices = new ArrayList<>();
		for (var category : categories) {
			Component name = Component.literal(category.source() + "  /  ").append(category.title());
			choices.add(new Choice(name, category.id() + " " + category.definition(), choices.size()));
		}
		choose("category_picker", choices, choice -> CategoryPreviewScreen.open(this, categories.get(choice.index())));
	}

	private void browse() {
		choose("library", WorkbenchCatalog.recipes(minecraft.level), choice -> {
			ResourceLocation id = ResourceLocation.parse(choice.label().getString());
			try {
				RecipeWorkbenchNetwork.requestTemplate(id);
				pending = id;
				waitTicks = 0;
				message(true, text("loading", id));
				rebuildWidgets();
			} catch (IllegalArgumentException ex) {
				message(false, text("limit"));
			}
		});
	}

	public void template(ResourceLocation id, String json, Component error) {
		if (!id.equals(pending)) {
			return;
		}
		pending = null;
		var holder = minecraft.level.getRecipeManager().byKey(id).orElse(null);
		if (error != null || holder == null) {
			message(false, error != null ? error : text("invalid_template"));
			rebuildWidgets();
			return;
		}
		try {
			RecipeDraft next = parse(json);
			boolean owned = WorkbenchCatalog.owned(id);
			String suffix = owned ? id.getPath().substring("workbench/".length())
				: "copy/" + id.getNamespace() + "/" + id.getPath();
			edit(() -> {
				type = BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType());
				draft = next;
				path = suffix.length() <= 238 ? suffix : "";
				selected = 0;
			});
			baseline = snapshot();
			dirty = false;
			message(true, text(owned ? "loaded" : "cloned", id));
		} catch (RuntimeException ex) {
			message(false, text("invalid_template"));
			rebuildWidgets();
		}
	}

	private static RecipeDraft parse(String json) {
		JsonObject object = RecipeChecks.parse(json);
		ResourceLocation serializer = ResourceLocation.parse(object.get("type").getAsString());
		if (!BuiltInRegistries.RECIPE_SERIALIZER.containsKey(serializer)) {
			throw new IllegalArgumentException("Unknown recipe serializer");
		}
		return new RecipeDraft(object);
	}

	private boolean replaceJson(String json) {
		try {
			RecipeDraft next = parse(json);
			ResourceLocation serializer = ResourceLocation.parse(next.serializer());
			edit(() -> {
				draft = next;
				type = RecipeDefinitions.typeFor(serializer, type);
				selected = 0;
			});
			return true;
		} catch (RuntimeException ex) {
			return false;
		}
	}

	private State snapshot() {
		return new State(type, draft.json(), selected, path);
	}

	private void edit(Runnable change) {
		State before = snapshot();
		change.run();
		if (!before.json().equals(draft.json()) || !before.path().equals(path) || !before.type().equals(type)) {
			history.push(before);
		}
		status = null;
		if (minecraft.screen == this) {
			rebuildWidgets();
		}
	}

	private void travel(boolean redo) {
		if (redo ? !history.canRedo() : !history.canUndo()) {
			return;
		}
		State state = redo ? history.redo(snapshot()) : history.undo(snapshot());
		type = state.type();
		draft = new RecipeDraft(state.json());
		selected = state.selection();
		path = state.path();
		status = null;
		rebuildWidgets();
	}

	private void select(int index) {
		selected = index;
		rebuildWidgets();
	}

	private void pick() {
		Field field = fields.get(selected);
		choose("materials", WorkbenchCatalog.materials(field),
			choice -> edit(() -> draft.assign(field, choice.searchKey())));
	}

	private void editSlot() {
		if (!fields.isEmpty() && !fields.get(selected).readOnly()) {
			minecraft.setScreen(new RecipeEditScreen(this, draft, fields.get(selected), this::edit));
		}
	}

	private void clear() {
		Field field = fields.get(selected);
		if (!field.readOnly()) {
			edit(() -> draft.put(field, null));
		}
	}

	private void adjust(int sign) {
		Field field = fields.get(selected);
		String key = field.quantity();
		try {
			long current = Integer.parseInt(field.number(key, "1"));
			int step = field.fluid() ? (hasShiftDown() ? 1000 : 50) : hasShiftDown() ? 10 : 1;
			int value = Math.clamp(current + sign * step, 1, field.fluid() ? Integer.MAX_VALUE : 99);
			edit(() -> field.setNumber(key, value));
		} catch (NumberFormatException ex) {
			message(false, text("invalid_number", text(key)));
		}
	}

	private void add(Role role) {
		if (draft.canAdd(role, true) && draft.canAdd(role, false)) {
			choose("add_slot", List.of(new Choice(text("item"), "", 0), new Choice(text("fluid"), "", 1)),
				choice -> append(role, choice.index() == 1));
		} else {
			append(role, draft.canAdd(role, true));
		}
	}

	private void append(Role role, boolean fluid) {
		edit(() -> {
			draft.add(role, fluid);
			locate(role, draft.json().getAsJsonArray(role.array()).size() - 1);
		});
	}

	private void locate(Role role, int index) {
		List<Field> next = draft.fields();
		for (int i = 0; i < next.size(); i++) {
			if (next.get(i).role() == role && next.get(i).index() == index) {
				selected = i;
				return;
			}
		}
	}

	private record Action(Component name, Runnable action) {
		Action(String key, Runnable run) {
			this(text(key), run);
		}
	}

	private void menu(String key, List<Action> actions) {
		List<Choice> choices = new ArrayList<>();
		for (Action action : actions) {
			choices.add(new Choice(action.name(), "", choices.size()));
		}
		choose(key, choices, choice -> actions.get(choice.index()).action().run());
	}

	private void steps() {
		JsonArray sequence = draft.json().getAsJsonArray("sequence");
		List<Action> actions = new ArrayList<>();
		actions.add(new Action("add_step", () -> {
			List<ResourceLocation> machines = AssemblySteps.MACHINES.stream().map(ResourceLocation::parse).toList();
			ids("add_step", machines, id -> edit(() -> AssemblySteps.append(draft.json(), id.toString())));
		}));
		for (int i = 0; i < sequence.size(); i++) {
			int index = i;
			String type = AssemblySteps.machine(sequence.get(i));
			ResourceLocation id = type == null ? null : ResourceLocation.tryParse(type);
			Component label = id == null ? text("locked") : RecipeDefinitions.label(id);
			actions.add(new Action(Component.literal((i + 1) + "  /  ").append(label), () -> stepMenu(index)));
		}
		menu("steps", actions);
	}

	private void stepMenu(int index) {
		JsonArray sequence = draft.json().getAsJsonArray("sequence");
		List<Action> actions = new ArrayList<>();
		for (int i = 0; i < fields.size(); i++) {
			if (fields.get(i).label().startsWith((index + 1) + " / ") && !fields.get(i).readOnly()) {
				int target = i;
				actions.add(new Action("edit_slot", () -> {
					select(target);
					editSlot();
				}));
				break;
			}
		}
		listActions(actions, index, sequence.size(), true, op -> edit(() -> RecipeDraft.changeList(sequence, index, op)));
		menu("steps", actions);
	}

	private void actions() {
		Field field = fields.get(selected);
		List<Action> actions = new ArrayList<>();
		if (field.index() >= 0) {
			int size = draft.json().getAsJsonArray(field.role().array()).size();
			listActions(actions, field.index(), size, draft.canAdd(field.role(), field.fluid()), op -> listEdit(field, op));
		}
		if (canAdd(Role.INPUT)) {
			actions.add(new Action("add_input", () -> add(Role.INPUT)));
		}
		if (canAdd(Role.OUTPUT)) {
			actions.add(new Action("add_output", () -> add(Role.OUTPUT)));
		}
		menu("actions", actions);
	}

	private static void listActions(List<Action> actions, int index, int size, boolean copy, Consumer<Operation> edit) {
		if (copy) {
			actions.add(new Action("duplicate", () -> edit.accept(Operation.COPY)));
		}
		if (index > 0) {
			actions.add(new Action("earlier", () -> edit.accept(Operation.EARLIER)));
		}
		if (index + 1 < size) {
			actions.add(new Action("later", () -> edit.accept(Operation.LATER)));
		}
		actions.add(new Action("remove", () -> edit.accept(Operation.REMOVE)));
	}

	private void listEdit(Field field, Operation op) {
		edit(() -> {
			if (draft.changeList(field, op)) {
				int last = draft.json().getAsJsonArray(field.role().array()).size() - 1;
				int next = switch (op) {
					case COPY -> last;
					case REMOVE -> Math.min(last, field.index());
					case EARLIER -> field.index() - 1;
					case LATER -> field.index() + 1;
				};
				if (next >= 0) {
					locate(field.role(), next);
				}
			}
		});
	}

	public Rect2i panelBounds() {
		return new Rect2i(x, y, w, h);
	}

	/** The viewer filters its highlights by material kind and never transfers a real stack. */
	public List<Rect2i> ghostSlots(boolean fluid) {
		return busy() || canvas == null ? List.of() : canvas.ghostSlots(fluid);
	}

	public boolean acceptGhost(int index, boolean fluid, ResourceLocation id) {
		int target = canvas.ghostIndex(index, fluid);
		if (busy() || target < 0 || id == null || WorkbenchCatalog.normalize(id.toString(), fields.get(target)) == null) {
			return false;
		}
		edit(() -> {
			selected = target;
			draft.put(fields.get(target), id);
		});
		return true;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (busy()) {
			return true;
		}
		int target = canvas.at(mx, my);
		if (target >= 0 && (button == 0 || button == 1)) {
			boolean repeat = selected == target;
			select(target);
			if (button == 1) {
				clear();
			} else if (repeat) {
				editSlot();
			}
			return true;
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (!busy() && dy != 0 && mx >= x + 7 && mx < x + split && my >= y + body && my < y + footer) {
			if (canvas.pages() > 1) {
				select(canvas.flip(dy < 0 ? 1 : -1));
				return true;
			}
		}
		return super.mouseScrolled(mx, my, dx, dy);
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (!busy() && hasControlDown()) {
			switch (key) {
				case GLFW.GLFW_KEY_Z -> travel(hasShiftDown());
				case GLFW.GLFW_KEY_Y -> travel(true);
				case GLFW.GLFW_KEY_S -> save();
				case GLFW.GLFW_KEY_O -> browse();
				default -> {
					return super.keyPressed(key, scan, modifiers);
				}
			}
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}

	private boolean validate() {
		if (!RecipeChecks.fits(draft.json().toString())) {
			message(false, text("limit"));
			return false;
		}
		for (int i = 0; i < fields.size(); i++) {
			Field field = fields.get(i);
			if (field.readOnly() || field.cell() >= 0 && field.item() == null) {
				continue;
			}
			if (field.item() == null || WorkbenchCatalog.normalize(field.item(), field) == null) {
				select(i);
				message(false, text("check_slot", field.label()));
				return false;
			}
		}
		try {
			var ops = minecraft.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
			Recipe<?> recipe = Recipe.CODEC.parse(ops, draft.json()).getOrThrow(IllegalArgumentException::new);
			RecipeChecks.validate(recipe);
			type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
			message(true, text("valid", type));
			return true;
		} catch (RuntimeException ex) {
			String reason = ex.getMessage();
			if (reason == null || reason.isBlank()) {
				message(false, text("invalid_template"));
			} else {
				message(false, Component.translatable("cfhcore.workbench.net.invalid",
					reason.substring(0, Math.min(260, reason.length()))));
			}
			return false;
		}
	}

	private void save() {
		ResourceLocation id = RecipeChecks.target(path);
		if (id == null) {
			message(false, text("invalid_path"));
			return;
		}
		if (!validate()) {
			return;
		}
		if (minecraft.level.getRecipeManager().byKey(id).isPresent()) {
			minecraft.setScreen(new ConfirmScreen(yes -> {
				minecraft.setScreen(this);
				if (yes) {
					send(id);
				} else {
					status = null;
				}
			}, text("overwrite"), text("overwrite_detail", id)));
		} else {
			send(id);
		}
	}

	private void send(ResourceLocation id) {
		try {
			RecipeWorkbenchNetwork.save(type, id, draft.json().toString());
			saving = true;
			waitTicks = 0;
			message(true, text("saving"));
			rebuildWidgets();
		} catch (IllegalArgumentException ex) {
			message(false, text("limit"));
		}
	}

	private boolean busy() {
		return saving || pending != null;
	}

	@Override
	public void tick() {
		if (busy() && ++waitTicks > 400) {
			saving = false;
			pending = null;
			message(false, text("timeout"));
			rebuildWidgets();
		}
	}

	public void saveResult(boolean success, Component result) {
		if (saving) {
			saving = false;
			if (success) {
				baseline = snapshot();
			}
			message(success, result);
			rebuildWidgets();
		}
	}

	private void message(boolean success, Component result) {
		failed = !success;
		status = result;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		super.renderBackground(g, mx, my, tick);
		OrbitalStyle.panel(g, x, y, w, h);
		g.fill(x + 8, y + 9, x + 10, y + 20, dirty ? OrbitalStyle.AMBER : OrbitalStyle.SIGNAL);
		line(g, dirty ? title.copy().append(" *") : title, 15, 14, w - 24 - 4 * Math.min(52, (w - 115) / 4),
			OrbitalStyle.TEXT);
		int right = w - (AssemblySteps.supported(draft.json()) ? 190 : 136);
		g.fill(x + 7, y + 27, x + right, y + 44, OrbitalStyle.INSET);
		line(g, Component.literal(draft.serializer()), 12, 35, right - 16, OrbitalStyle.SIGNAL);
		if (mx >= x + 7 && mx < x + right && my >= y + 27 && my < y + 44) {
			setTooltipForNextRenderPass(text("draft", type, draft.serializer()));
		}
		canvas.render(g, font, mx, my);
		OrbitalStyle.panel(g, x + split + 2, y + body, w - split - 9, footer - body - 5);
		if (!fields.isEmpty()) {
			drawInspector(g);
			int hover = canvas.at(mx, my);
			if (hover >= 0) {
				Field field = fields.get(hover);
				Component info = field.item() == null ? text(field.readOnly() ? "locked" : "empty")
					: Component.literal(field.item());
				if (field.fluid() && !field.readOnly()) {
					info = info.copy().append("  /  ").append(text("volume", field.number("amount", "1")));
				}
				setTooltipForNextRenderPass(info.copy().append("\n").append(text("slot_hint")));
			}
		} else {
			g.drawWordWrap(font, text("json_hint"), x + split + 10, y + body + 10, w - split - 24, OrbitalStyle.MUTED);
		}
		Component detail = status == null ? text("shortcuts") : status;
		line(g, detail, 8, footer + 27, w - 16, status == null ? OrbitalStyle.MUTED
			: failed ? OrbitalStyle.ERROR : OrbitalStyle.SIGNAL);
		if (mx >= x && mx < x + w && my >= y + footer + 18 && my < y + h) {
			setTooltipForNextRenderPass(detail);
		}
	}

	private void drawInspector(GuiGraphics g) {
		Field field = fields.get(selected);
		int left = split + 9;
		int span = w - left - 13;
		int top = body + 12;
		Component role = Component.translatable(field.role() == Role.INPUT
			? "cfhcore.interface.recipe.input" : "cfhcore.interface.recipe.output");
		Component label = field.label().equals("transitional_item")
			? text("transitional") : Component.literal(field.label());
		line(g, role.copy().append("  /  ").append(label), left, top, span, OrbitalStyle.AMBER);
		String id = field.item();
		if (id == null) {
			line(g, text(field.readOnly() ? "locked" : "empty"), left, top + 19, span, OrbitalStyle.MUTED);
		} else {
			var icon = canvas.selectedIcon();
			int iconWidth = icon.isEmpty() ? 0 : 23;
			if (!icon.isEmpty()) {
				g.fill(x + left, y + top + 10, x + left + 20, y + top + 30, OrbitalStyle.INSET);
				g.renderItem(icon, x + left + 2, y + top + 12);
			}
			Component name = id.startsWith("#") ? text(field.fluid() ? "fluid_tag" : "item_tag")
				: icon.isEmpty() ? text(field.fluid() ? "fluid" : "item") : icon.getHoverName();
			line(g, name, left + iconWidth, top + 16, span - iconWidth, OrbitalStyle.TEXT);
			line(g, Component.literal(id), left + iconWidth, top + 28, span - iconWidth, OrbitalStyle.MUTED);
		}
		if (RecipeEditScreen.chance(draft, field)) {
			String chance = field.number("chance", "1");
			Component odds = draft.serializer().equals("create:sequenced_assembly")
				? text("weight_value", chance) : text("chance_value", RecipeEditScreen.percent(chance));
			int row = top + 44 + Math.max(0, h - 232) / 3;
			line(g, odds, left, row, span, OrbitalStyle.SIGNAL);
			if (!draft.serializer().equals("create:sequenced_assembly")) {
				int bar = y + row + 7;
				int length = RecipeEditScreen.chanceWidth(chance, span);
				g.fill(x + left, bar, x + left + span, bar + 2, OrbitalStyle.INSET);
				g.fill(x + left, bar, x + left + length, bar + 2, OrbitalStyle.SIGNAL);
			}
		}
		if (field.quantity() != null) {
			String quantity = field.number(field.quantity(), "1");
			Component value = field.fluid() ? text("volume", quantity) : Component.literal("x " + quantity);
			DSPButton.label(g, font, value, x + left + 18, y + footer - 62, span - 36, 1F, OrbitalStyle.TEXT, true);
		}
	}

	private void line(GuiGraphics g, Component value, int left, int center, int span, int color) {
		DSPButton.label(g, font, value, x + left, y + center, span, 1F, color, false);
	}

	@Override
	public void onClose() {
		if (pending != null) {
			pending = null;
			status = null;
			rebuildWidgets();
			return;
		}
		if (dirty && !saving) {
			minecraft.setScreen(new ConfirmScreen(yes -> minecraft.setScreen(yes ? null : this),
				text("discard"), text("discard_detail")));
		} else {
			super.onClose();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
