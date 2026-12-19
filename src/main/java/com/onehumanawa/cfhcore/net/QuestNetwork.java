package com.onehumanawa.cfhcore.net;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;
import com.onehumanawa.cfhcore.content.quest.QuestData;
import com.onehumanawa.cfhcore.content.quest.QuestEvents;
import com.onehumanawa.cfhcore.content.quest.QuestPatch;

/** Optional main-thread channel. Requests carry intent, never player identity, progress totals or item rewards. */
public final class QuestNetwork {
	private static final CustomPacketPayload.Type<Request> REQUEST = new CustomPacketPayload.Type<>(CFHCore.location("quest_action"));
	private static final CustomPacketPayload.Type<Sync> SYNC = new CustomPacketPayload.Type<>(CFHCore.location("quest_sync"));
	private static Consumer<Sync> receiver;

	private QuestNetwork() {}

	public record Request(String action, String id, String value, String scope, String revision) implements CustomPacketPayload {
		@Override
		public Type<Request> type() {
			return REQUEST;
		}
	}

	public record Sync(String revision, String book, String view, String action, String message) implements CustomPacketPayload {
		@Override
		public Type<Sync> type() {
			return SYNC;
		}
	}

	public static void register(IEventBus bus) {
		bus.addListener(QuestNetwork::payloads);
		NeoForge.EVENT_BUS.addListener(QuestNetwork::commands);
		QuestEvents.register(NeoForge.EVENT_BUS);
	}

	public static void receive(Consumer<Sync> handler) {
		receiver = handler;
	}

	private static void payloads(RegisterPayloadHandlersEvent event) {
		var registrar = event.registrar("1").optional();
		var key = ByteBufCodecs.stringUtf8(64);
		registrar.playToServer(REQUEST, StreamCodec.composite(key, Request::action, key, Request::id,
			ByteBufCodecs.stringUtf8(QuestPatch.LIMIT), Request::value, key, Request::scope, key, Request::revision, Request::new),
			QuestNetwork::handle);
		registrar.playToClient(SYNC, StreamCodec.composite(key, Sync::revision,
			ByteBufCodecs.stringUtf8(QuestBook.MAX_TEXT), Sync::book, ByteBufCodecs.stringUtf8(QuestBook.MAX_VIEW), Sync::view,
			key, Sync::action, key, Sync::message, Sync::new), (packet, context) -> {
				if (receiver != null) {
					receiver.accept(packet);
				}
			});
	}

	public static boolean supported(ServerPlayer player) {
		return player.connection.hasChannel(SYNC);
	}

	public static void send(ServerPlayer player, String revision, String book, String view, String action, String message) {
		PacketDistributor.sendToPlayer(player, new Sync(revision, book, view, action, message));
	}

	public static void request(Request request) {
		PacketDistributor.sendToServer(request);
	}

	private static void commands(RegisterCommandsEvent event) {
		var root = Commands.literal("cfhcore");
		var quests = Commands.literal("quests").executes(ctx -> open(ctx.getSource().getPlayerOrException(), "quests"));
		quests.then(Commands.literal("reload").requires(source -> source.hasPermission(2)).executes(ctx -> {
			var server = ctx.getSource().getServer();
			var data = QuestData.get(server);
			try {
				data.reload(server);
				data.broadcast(server, true);
				ctx.getSource().sendSuccess(() -> Component.translatable("cfhcore.quests.reloaded"), true);
				return 1;
			} catch (Exception ex) {
				CFHCore.LOGGER.warn("Cannot reload quest book", ex);
				ctx.getSource().sendFailure(Component.translatable("cfhcore.quests.error.io"));
				return 0;
			}
		}));
		quests.then(Commands.literal("signal").requires(source -> source.hasPermission(2))
			.then(Commands.argument("player", EntityArgument.player())
				.then(Commands.argument("key", ResourceLocationArgument.id())
					.then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000)).executes(ctx -> {
						QuestEvents.signal(EntityArgument.getPlayer(ctx, "player"),
							ResourceLocationArgument.getId(ctx, "key"), IntegerArgumentType.getInteger(ctx, "amount"));
						return 1;
					})))));
		root.then(quests);
		root.then(Commands.literal("team").executes(ctx -> open(ctx.getSource().getPlayerOrException(), "team")));
		event.getDispatcher().register(root);
	}

	private static int open(ServerPlayer player, String page) {
		var data = QuestData.get(player.server);
		if (!data.ready() || !supported(player)) {
			player.sendSystemMessage(Component.translatable("cfhcore.quests.error." + (data.ready() ? "channel" : "io")));
			return 0;
		}
		data.sync(player, true, page, "");
		return 1;
	}

	private static void handle(Request request, IPayloadContext context) {
		ServerPlayer player = (ServerPlayer) context.player();
		var data = QuestData.get(player.server);
		String actor = player.getStringUUID();
		if (!data.ready()) {
			player.sendSystemMessage(Component.translatable("cfhcore.quests.error.io"));
			return;
		}
		if (!data.allow(actor, player.server.getTickCount())) {
			data.sync(player, false, "error", "busy");
			return;
		}
		try {
			var ledger = data.ledger();
			QuestBook.require(data.revision().equals(request.revision) && ledger.scope(actor).equals(request.scope), "stale");
			String id = request.id;
			if (request.action.equals("save") || request.action.equals("delete") || request.action.equals("patch")) {
				if (request.action.equals("patch")) {
					data.patch(player, request.value);
				} else {
					QuestBook.require(request.action.equals("delete") == request.value.isEmpty(), "fields");
					data.edit(player, id, request.value);
				}
				for (var other : player.server.getPlayerList().getPlayers()) {
					QuestEvents.refresh(other);
					data.sync(other, true, other == player ? "saved" : "", "");
				}
				return;
			}
			List<String> previous = ledger.members(actor);
			switch (request.action) {
				case "create" -> ledger.create(actor, request.value.strip());
				case "rename" -> ledger.rename(actor, request.value.strip());
				case "invite" -> {
					var target = player.server.getPlayerList().getPlayerByName(request.value);
					QuestBook.require(target != null && supported(target), "offline");
					ledger.invite(actor, target.getStringUUID(), System.currentTimeMillis());
					data.sync(target, false, "invited", "");
				}
				case "accept", "decline" -> ledger.reply(actor, id, request.action.equals("accept"), System.currentTimeMillis());
				case "leave" -> ledger.leave(actor, actor);
				case "kick" -> ledger.leave(actor, id);
				case "transfer" -> ledger.transfer(actor, id);
				case "disband" -> ledger.disband(actor);
				case "pin" -> {
					QuestBook.require(id.isEmpty() || data.book().get(id) != null, "missing");
					ledger.pin(actor, id);
				}
				case "claim" -> claim(player, data, id);
				case "collect" -> {
					QuestBook.require(!player.isSpectator(), "permission");
					var quests = ledger.claimAll(data.book(), actor);
					QuestBook.require(!quests.isEmpty(), "claimed");
					data.setDirty();
					quests.forEach(quest -> award(player, quest));
				}
				case "finish" -> {
					QuestBook.require(QuestData.editor(player), "permission");
					ledger.finish(data.book(), actor, id, request.value.equals("branch"));
				}
				case "goal" -> {
					contribute(player, data, id, Integer.parseInt(request.value));
					QuestEvents.refresh(player);
				}
				default -> throw new IllegalArgumentException("fields");
			}
			data.changed(actor);
			for (String member : previous) {
				if (!ledger.scope(actor).equals(ledger.scope(member))) {
					data.changed(member);
				}
			}
			data.sync(player, false, "ok", request.action);
			if (request.action.equals("disband") || request.action.equals("rename") || request.action.equals("transfer")) {
				data.broadcast(player.server, false);
			}
		} catch (IOException e) {
			CFHCore.LOGGER.warn("Cannot save quest book", e);
			data.sync(player, false, "error", "io");
		} catch (RuntimeException e) {
			String key = e.getMessage();
			if (key == null || !key.matches("[a-z]{2,24}")) {
				key = "fields";
			}
			data.sync(player, key.equals("stale"), "error", key);
		}
	}

	private static void contribute(ServerPlayer player, QuestData data, String id, int index) {
		String actor = player.getStringUUID();
		var quest = data.ledger().unlocked(data.book(), actor, id);
		QuestBook.require(!player.isSpectator() && index >= 0 && index < quest.goals().size(), "permission");
		var goal = quest.goals().get(index);
		var counts = data.ledger().progress(actor);
		int current = goal.value(id, counts);
		QuestBook.require(current < goal.count(), "complete");
		QuestBook.require(goal.type() == Kind.CHECK || goal.type() == Kind.SUBMIT, "automatic");
		int added = goal.type() == Kind.CHECK ? 1 : QuestEvents.inventory(player, goal, goal.count() - current);
		QuestBook.require(added > 0, "inventory");
		counts.put(goal.key(id), current + added);
	}

	private static void claim(ServerPlayer player, QuestData data, String id) {
		QuestBook.require(!player.isSpectator(), "permission");
		var quest = data.ledger().claim(data.book(), player.getStringUUID(), id);
		data.setDirty();
		award(player, quest);
	}

	private static void award(ServerPlayer player, QuestBook.Quest quest) {
		for (var reward : quest.rewards()) {
			var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(reward.item()));
			int remaining = reward.count();
			while (remaining > 0) {
				int size = Math.min(remaining, item.getDefaultInstance().getMaxStackSize());
				player.getInventory().placeItemBackInInventory(new ItemStack(item, size));
				remaining -= size;
			}
		}
	}
}
