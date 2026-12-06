package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.function.Predicate;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;

/** Native multiline escape hatch for serializers without a known visual form. */
final class WorkbenchJsonScreen extends Screen {
	private final Screen parent;
	private final Predicate<String> apply;
	private String draft;
	private boolean invalid;

	WorkbenchJsonScreen(Screen parent, String json, Predicate<String> apply) {
		super(RecipeWorkbenchScreen.text("json_title"));
		this.parent = parent;
		this.draft = new GsonBuilder().setPrettyPrinting().create().toJson(JsonParser.parseString(json));
		this.apply = apply;
	}

	@Override
	protected void init() {
		int w = Math.min(470, width - 20);
		var input = new MultiLineEditBox(font, (width - w) / 2, 28, w, height - 76,
			RecipeWorkbenchScreen.text("json"), title);
		input.setCharacterLimit(16000);
		input.setValue(draft);
		input.setValueListener(value -> draft = value);
		addRenderableWidget(input);
		addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, b -> onClose())
			.bounds(width / 2 - 85, height - 25, 82, 18).build());
		addRenderableWidget(Button.builder(RecipeWorkbenchScreen.text("apply"), b -> {
			if (apply.test(draft)) {
				onClose();
			} else {
				invalid = true;
			}
		}).bounds(width / 2 + 3, height - 25, 82, 18).build());
		setInitialFocus(input);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.renderBackground(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(font, title, width / 2, 12, OrbitalStyle.TEXT);
		if (invalid) {
			graphics.drawCenteredString(font, RecipeWorkbenchScreen.text("invalid_template"), width / 2,
				height - 41, OrbitalStyle.ERROR);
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
