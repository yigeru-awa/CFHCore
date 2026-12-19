package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.UUID;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.quest.QuestLedger;
import com.onehumanawa.cfhcore.content.quest.QuestLedger.Member;
import com.onehumanawa.cfhcore.content.quest.client.QuestDropdown.Choice;

final class TeamScreen extends QuestPage {
	private int x, y, w, first, rows;
	private String name, invite = "", scope;
	private QuestLedger.View current;

	TeamScreen(Screen parent) {
		super(parent, "team");
	}

	@Override
	protected void init() {
		bounds(434, 317);
		x = left + 10;
		w = span - 20;
		current = view();
		if (!current.scope().equals(scope)) {
			name = current.name();
			scope = current.scope();
			first = 0;
			invite = "";
		}
		button(right - 65, top + 6, 56, "back", this::onClose);
		int row = top + 37;
		if (current.leader() || !current.grouped()) {
			input(x, row, w - 90, "team.name", name, 28, v -> name = v);
			String action = current.leader() ? "rename" : "create";
			button(x + w - 86, row, 86, action, () -> QuestClient.send(action, "", name));
			row += 22;
		}
		if (current.leader()) {
			input(x, row, w - 114, "player", invite, 32, v -> invite = v);
			int anchor = row;
			button(x + w - 110, row, 20, Component.literal("v"), () -> online(anchor));
			button(x + w - 86, row, 86, "invite", () -> QuestClient.send("invite", "", invite));
			row += 22;
		}
		y = row + 19;
		rows = Math.max(1, (bottom - y - 51) / 22);
		first = Math.clamp(first, 0, Math.max(0, size() - rows));
		for (int i = first; i < Math.min(first + rows, size()); i++) {
			int yy = y + (i - first) * 22;
			if (!current.grouped()) {
				var invitation = current.invitations().get(i);
				button(x + w - 112, yy, 54, "accept", () -> confirm(t("join", invitation.name()), t("share"),
					() -> QuestClient.send("accept", invitation.id(), "")));
				button(x + w - 55, yy, 55, "decline", () -> QuestClient.send("decline", invitation.id(), ""));
			} else if (current.leader()) {
				var member = current.members().get(i);
				if (!member.id().equals(current.self())) {
					memberButton(yy, w - 122, "transfer", member);
					memberButton(yy, w - 59, "kick", member);
				}
			}
		}
		int foot = bottom - 25;
		button(x, foot, 22, Component.literal("<"), () -> scroll(-rows)).active = first > 0;
		button(x + 85, foot, 22, Component.literal(">"), () -> scroll(rows)).active = first + rows < size();
		if (current.grouped()) {
			String action = current.leader() ? "disband" : "leave";
			button(x + w - 101, foot, 101, action, () -> confirm(t(action + ".confirm", current.name()),
				t("retain"), () -> QuestClient.send(action, "", "")));
		}
	}

	private void memberButton(int y, int dx, String action, Member member) {
		button(x + dx, y, 59, action, () -> confirm(t(action + ".confirm", member.name()),
			t(action.equals("transfer") ? "transfer.info" : "retain"), () -> QuestClient.send(action, member.id(), "")));
	}

	private void online(int anchor) {
		var connection = minecraft.getConnection();
		if (connection == null) {
			return;
		}
		var options = new ArrayList<Choice>();
		for (var info : connection.getOnlinePlayers()) {
			var profile = info.getProfile();
			if (current.members().stream().noneMatch(m -> m.id().equals(profile.getId().toString()))) {
				options.add(new Choice(Component.literal(profile.getName()), profile.getName(), options.size()));
			}
		}
		pick(x, anchor, w - 90, "player", options, choice -> {
			invite = choice.searchKey();
			rebuildWidgets();
		});
	}

	private int size() {
		return current.grouped() ? current.members().size() : current.invitations().size();
	}

	private void scroll(int delta) {
		first += delta;
		rebuildWidgets();
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (dy != 0 && size() > rows) {
			scroll(dy > 0 ? -1 : 1);
			return true;
		}
		return super.mouseScrolled(mx, my, dx, dy);
	}

	@Override
	void update(String action, String message, boolean refresh) {
		super.update(action, message, refresh);
		var next = view();
		if (!current.scope().equals(next.scope()) || !current.name().equals(next.name()) || !current.owner().equals(next.owner())
				|| !current.members().equals(next.members()) || !current.invitations().equals(next.invitations()) || message.equals("invite")) {
			if (message.equals("invite")) {
				invite = "";
			}
			name = next.name();
			rebuildWidgets();
		}
	}

	@Override
	void paint(GuiGraphics g, int mx, int my) {
		g.renderItem(icon(current.grouped() ? "minecraft:campfire" : "minecraft:lantern"), x, top + 7);
		line(g, current.grouped() ? Component.literal(current.name()) : t("solo"), x + 22, top + 11, w - 85, BLUE);
		int total = QuestClient.book.quests().size();
		int completed = QuestClient.done.size();
		var mesh = OrbitalGeometry.widget(g, 0);
		mesh.horizontal(x, top + 29, (float) w * completed / Math.max(1, total), 1.5F, BLUE, MINT);
		for (int i = first; i < Math.min(first + rows, size()); i++) {
			int yy = y + (i - first) * 22;
			mesh.plate(x, yy, w, 19, 5F, i % 2 == 0 ? 0x66347091 : 0x441E5172, 0x44081932);
		}
		mesh.finish();
		Component section = current.grouped() ? t("members", size(), QuestLedger.LIMIT) : t("inbox", size());
		Component count = t("progress", completed, total);
		line(g, section, x, y - 13, w - font.width(count) - 6, GOLD);
		g.drawString(font, count, x + w - font.width(count), y - 13, MINT, false);
		for (int i = first; i < Math.min(first + rows, size()); i++) {
			int yy = y + (i - first) * 22;
			if (current.grouped()) {
				Member member = current.members().get(i);
				var connection = minecraft.getConnection();
				var id = UUID.fromString(member.id());
				var online = connection == null ? null : connection.getPlayerInfo(id);
				var skin = online == null ? DefaultPlayerSkin.get(id) : online.getSkin();
				PlayerFaceRenderer.draw(g, skin, x + 4, yy + 2, 15);
				int status = online == null ? 0xFF688094 : MINT;
				var marker = OrbitalGeometry.widget(g, 0);
				marker.rounded(x + 15, yy + 13, 6, 6, 3, 1, BASE, status, status);
				marker.finish();
				boolean leader = member.id().equals(current.owner());
				Component who = leader ? t("leader", member.name()) : Component.literal(member.name());
				line(g, who, x + 25, yy + 5, w - (current.leader() && !leader ? 152 : 28), leader ? GOLD : TEXT);
			} else {
				var invitation = current.invitations().get(i);
				line(g, Component.literal(invitation.name()), x + 4, yy + 1, w - 122, TEXT);
				line(g, t("from", invitation.owner()), x + 4, yy + 11, w - 122, DIM);
			}
		}
		if (size() == 0) {
			line(g, t("no.invites"), x, y + 6, w, DIM);
		}
		line(g, t("team.hint"), x, bottom - 42, w, BLUE);
		String page = (size() == 0 ? 0 : first + 1) + "-" + Math.min(first + rows, size()) + " / " + size();
		g.drawCenteredString(font, page, x + 54, bottom - 20, DIM);
	}
}
