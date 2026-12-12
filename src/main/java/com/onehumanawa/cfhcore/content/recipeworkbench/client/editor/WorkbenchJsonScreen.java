package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.function.Predicate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.recipeworkbench.storage.RecipeChecks;
import com.onehumanawa.cfhcore.net.RecipeWorkbenchNetwork;

/** The text editor has room for whitespace. Only compacted JSON counts toward the network payload limit. */
final class WorkbenchJsonScreen extends Screen {
	private static final Gson PRETTY = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();
	private static final int MAX_EDIT = RecipeWorkbenchNetwork.MAX_JSON * 4;
	private final Screen parent;
	private final Predicate<String> apply;
	private String draft;
	private Component status;
	private MultiLineEditBox input;

	WorkbenchJsonScreen(Screen parent, String json, Predicate<String> apply) {
		super(RecipeWorkbenchScreen.text("json_title"));
		this.parent = parent;
		this.draft = formatted(json);
		this.apply = apply;
	}

	private static String formatted(String json) {
		String pretty = PRETTY.toJson(RecipeChecks.parse(json));
		return pretty.length() <= MAX_EDIT ? pretty : json;
	}

	@Override
	protected void init() {
		int w = Math.min(484, width - 24);
		int left = (width - w) / 2;
		input = new MultiLineEditBox(font, left, 28, w, height - 80, RecipeWorkbenchScreen.text("json"), title);
		input.setCharacterLimit(Math.max(draft.length(), MAX_EDIT));
		input.setValue(draft);
		input.setValueListener(value -> {
			draft = value;
			status = null;
		});
		addRenderableWidget(input);
		int step = w / 5;
		button(left, step, CommonComponents.GUI_BACK, this::onClose);
		button(left + step, step, RecipeWorkbenchScreen.text("copy"), () -> {
			minecraft.keyboardHandler.setClipboard(draft);
			status = RecipeWorkbenchScreen.text("copied");
		});
		button(left + step * 2, step, RecipeWorkbenchScreen.text("paste"),
			() -> update(minecraft.keyboardHandler.getClipboard(), false));
		button(left + step * 3, step, RecipeWorkbenchScreen.text("format"), () -> update(draft, false));
		button(left + step * 4, step, RecipeWorkbenchScreen.text("apply"), () -> update(draft, true));
		setInitialFocus(input);
	}

	private void button(int x, int step, Component name, Runnable action) {
		addRenderableWidget(Button.builder(name, b -> action.run()).bounds(x, height - 26, step - 2, 18).build());
	}

	private void update(String source, boolean submit) {
		try {
			if (source.length() > MAX_EDIT) {
				status = RecipeWorkbenchScreen.text("limit");
				return;
			}
			if (submit) {
				String compact = RecipeChecks.parse(source).toString();
				if (!RecipeChecks.fits(compact)) {
					status = RecipeWorkbenchScreen.text("limit");
				} else if (apply.test(compact)) {
					onClose();
				} else {
					status = RecipeWorkbenchScreen.text("invalid_template");
				}
			} else {
				input.setValue(formatted(source));
			}
		} catch (IllegalArgumentException ex) {
			status = RecipeWorkbenchScreen.text("invalid_template");
		}
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.renderBackground(graphics, mouseX, mouseY, delta);
		int w = Math.min(484, width - 24);
		OrbitalStyle.panel(graphics, (width - w) / 2 - 8, 4, w + 16, height - 8);
		graphics.drawCenteredString(font, title, width / 2, 12, OrbitalStyle.SIGNAL);
		if (status != null) {
			graphics.drawCenteredString(font, status, width / 2, height - 41, OrbitalStyle.TEXT);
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
