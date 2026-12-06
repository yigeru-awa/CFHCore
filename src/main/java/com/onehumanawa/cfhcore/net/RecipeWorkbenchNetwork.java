package com.onehumanawa.cfhcore.net;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.server.level.ServerPlayer;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.recipeworkbench.storage.RecipeStore;

/** Optional play channel. Only the server can change files or the live recipe manager. */
public final class RecipeWorkbenchNetwork {
	public static final int MAX_JSON = 16000;
	private static final int MAX_UTF8 = 30000;
	private static final int MAX_ID = 256;
	private static final String PREFIX = "cfhcore.workbench.net.";
	private static final StreamCodec<RegistryFriendlyByteBuf, ResourceLocation> ID = ByteBufCodecs.stringUtf8(MAX_ID)
		.map(ResourceLocation::parse, ResourceLocation::toString).cast();
	private static final Type<Open> OPEN = channel("open");
	private static final Type<Delta> DELTA = channel("delta");
	private static final Type<Save> SAVE = channel("save");
	private static final Type<Result> RESULT = channel("result");
	private static final Type<Fetch> FETCH = channel("fetch");
	private static final Type<Template> TEMPLATE = channel("template");
	private static ClientReceiver client;
	private static int lastSave;
	private static int lastFetch;

	private RecipeWorkbenchNetwork() {
	}

	public static void register(IEventBus modBus) {
		modBus.addListener(RecipeWorkbenchNetwork::payloads);
		NeoForge.EVENT_BUS.addListener(RecipeWorkbenchNetwork::commands);
	}

	/** Installed exclusively by the physical client. Common packet registration has no screen references. */
	public static void setReceiver(ClientReceiver receiver) {
		client = receiver;
	}

	public interface ClientReceiver {
		void open();
		void result(boolean success, Component message);
		default void template(ResourceLocation id, String json, Component error) {
			// Kept for older workbench clients that explicitly request an existing template.
		}
		void delta(RecipeHolder<?> recipe);
	}

	private static <P extends CustomPacketPayload> Type<P> channel(String name) {
		return new Type<>(CFHCore.location("recipe_workbench/" + name));
	}

	private static void commands(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("cfhcore").then(Commands.literal("recipes")
			.requires(source -> source.hasPermission(2)).executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				if (!player.connection.hasChannel(OPEN)) {
					context.getSource().sendFailure(Component.translatable(PREFIX + "unavailable"));
					return 0;
				}
				PacketDistributor.sendToPlayer(player, Open.INSTANCE);
				return 1;
			})));
	}

	private static void payloads(RegisterPayloadHandlersEvent event) {
		var registrar = event.registrar("1").optional();
		registrar.playToClient(OPEN, StreamCodec.unit(Open.INSTANCE), (packet, context) -> {
			if (client != null) {
				lastSave++;
				lastFetch++;
				client.open();
			}
		});
		registrar.playToClient(DELTA, RecipeHolder.STREAM_CODEC.map(Delta::new, Delta::recipe), (packet, context) -> {
			if (client != null) client.delta(packet.recipe());
		});
		registrar.playToServer(SAVE, StreamCodec.composite(ByteBufCodecs.VAR_INT, Save::serial,
			ID, Save::recipeType, ID, Save::id, ByteBufCodecs.stringUtf8(MAX_JSON), Save::json, Save::new),
			RecipeWorkbenchNetwork::handleSave);
		registrar.playToClient(RESULT, StreamCodec.composite(ByteBufCodecs.VAR_INT, Result::serial,
			ByteBufCodecs.BOOL, Result::success, ComponentSerialization.STREAM_CODEC, Result::message, Result::new),
			(packet, context) -> {
				if (client != null && packet.serial == lastSave) {
					client.result(packet.success, packet.message);
				}
			});
		registrar.playToServer(FETCH, StreamCodec.composite(ByteBufCodecs.VAR_INT, Fetch::serial, ID, Fetch::id,
			Fetch::new), RecipeWorkbenchNetwork::handleFetch);
		registrar.playToClient(TEMPLATE, StreamCodec.composite(ByteBufCodecs.VAR_INT, Template::serial, ID, Template::id,
			ByteBufCodecs.stringUtf8(MAX_JSON), Template::json, ComponentSerialization.STREAM_CODEC, Template::message,
			Template::new), (packet, context) -> {
				if (client != null && packet.serial == lastFetch) {
					client.template(packet.id, packet.json, packet.json.isEmpty() ? packet.message : null);
				}
			});
	}

	public static void save(ResourceLocation type, ResourceLocation id, String json) {
		checkLength(json);
		checkId(type);
		checkId(id);
		PacketDistributor.sendToServer(new Save(++lastSave, type, id, json));
	}

	public static void requestTemplate(ResourceLocation id) {
		checkId(id);
		PacketDistributor.sendToServer(new Fetch(++lastFetch, id));
	}

	private static void checkId(ResourceLocation id) {
		if (id.toString().length() > MAX_ID) {
			throw new IllegalArgumentException("Recipe identifier is too long");
		}
	}

	private static void checkLength(String json) {
		if (json.isEmpty() || json.length() > MAX_JSON || json.getBytes(StandardCharsets.UTF_8).length > MAX_UTF8) {
			throw new IllegalArgumentException("Recipe exceeds the workbench size limit or is empty");
		}
	}

	private static void handleSave(Save request, IPayloadContext context) {
		ServerPlayer player = (ServerPlayer) context.player();
		if (!player.hasPermissions(2)) {
			context.reply(new Result(request.serial, false, Component.translatable(PREFIX + "permission")));
			return;
		}
		try {
			checkLength(request.json);
			boolean changed = RecipeStore.save(player, request.recipeType, request.id, request.json);
			Component message = Component.translatable(PREFIX + (changed ? "saved" : "unchanged"), request.id.toString());
			context.reply(new Result(request.serial, true, message));
		} catch (Exception ex) {
			context.reply(new Result(request.serial, false, failure(request.id, ex)));
		}
	}

	private static void handleFetch(Fetch request, IPayloadContext context) {
		ServerPlayer player = (ServerPlayer) context.player();
		if (!player.hasPermissions(2)) {
			context.reply(new Template(request.serial, request.id, "", Component.translatable(PREFIX + "permission")));
			return;
		}
		try {
			String json = RecipeStore.readTemplate(player, request.id);
			checkLength(json);
			context.reply(new Template(request.serial, request.id, json, Component.empty()));
		} catch (Exception ex) {
			context.reply(new Template(request.serial, request.id, "", failure(request.id, ex)));
		}
	}

	private static Component failure(ResourceLocation id, Exception ex) {
		if (ex instanceof IllegalArgumentException && ex.getMessage() != null) {
			String reason = ex.getMessage();
			return Component.translatable(PREFIX + "invalid", reason.substring(0, Math.min(220, reason.length())));
		}
		CFHCore.LOGGER.warn("Recipe workbench operation failed for {}", id, ex);
		return Component.translatable(PREFIX + (ex instanceof IOException ? "io" : "failed"));
	}

	/** Updated clients receive just one holder. Older connections keep the vanilla recipe/book sequence. */
	public static void sync(MinecraftServer server, RecipeHolder<?> recipe) {
		var delta = new Delta(recipe);
		ClientboundUpdateRecipesPacket fallback = null;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.connection.hasChannel(DELTA)) {
				PacketDistributor.sendToPlayer(player, delta);
			} else {
				if (fallback == null) fallback = new ClientboundUpdateRecipesPacket(server.getRecipeManager().getOrderedRecipes());
				player.connection.send(fallback);
				player.getRecipeBook().sendInitialRecipeBook(player);
			}
		}
	}

	private record Delta(RecipeHolder<?> recipe) implements CustomPacketPayload {
		@Override
		public Type<Delta> type() {
			return DELTA;
		}
	}

	private enum Open implements CustomPacketPayload {
		INSTANCE;

		@Override
		public Type<Open> type() {
			return OPEN;
		}
	}

	private record Save(int serial, ResourceLocation recipeType, ResourceLocation id, String json) implements CustomPacketPayload {
		@Override
		public Type<Save> type() {
			return SAVE;
		}
	}

	private record Result(int serial, boolean success, Component message) implements CustomPacketPayload {
		@Override
		public Type<Result> type() {
			return RESULT;
		}
	}

	private record Fetch(int serial, ResourceLocation id) implements CustomPacketPayload {
		@Override
		public Type<Fetch> type() {
			return FETCH;
		}
	}

	private record Template(int serial, ResourceLocation id, String json, Component message) implements CustomPacketPayload {
		@Override
		public Type<Template> type() {
			return TEMPLATE;
		}
	}
}
