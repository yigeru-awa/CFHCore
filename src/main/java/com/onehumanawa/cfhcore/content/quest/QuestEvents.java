package com.onehumanawa.cfhcore.content.quest;

import java.util.function.ToIntFunction;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.onehumanawa.cfhcore.content.quest.QuestBook.Goal;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;

/** Only events observed by the logical server may grant automatic progress. */
public final class QuestEvents {
	private QuestEvents() {}

	public static void register(IEventBus bus) {
		bus.addListener(QuestEvents::login);
		bus.addListener(QuestEvents::tick);
		bus.addListener(QuestEvents::flush);
		bus.addListener(QuestEvents::craft);
		bus.addListener(EventPriority.LOWEST, QuestEvents::mine);
		bus.addListener(EventPriority.LOWEST, QuestEvents::kill);
	}

	private static void login(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
			var data = QuestData.get(player.server);
			if (data.ready()) {
				String id = player.getStringUUID();
				if (data.ledger().identify(id, player.getGameProfile().getName())) {
					data.changed(id);
				}
				data.sync(player, true, "", "");
			}
		}
	}

	private static void flush(ServerTickEvent.Post event) {
		if (event.getServer().getTickCount() % 5 == 0) {
			QuestData.get(event.getServer()).flush(event.getServer());
		}
	}

	private static void tick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer
				|| (player.tickCount + player.getId()) % 20 != 0) {
			return;
		}
		refresh(player);
	}

	public static void refresh(ServerPlayer player) {
		advance(player, Kind.HAVE, goal -> inventory(player, goal, 0));
		String dimension = player.level().dimension().location().toString();
		advance(player, Kind.VISIT, goal -> dimension.equals(goal.target()) ? 1 : 0);
		advance(player, Kind.ADVANCEMENT, goal -> {
			var advancement = player.server.getAdvancements().get(ResourceLocation.parse(goal.target()));
			return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone() ? 1 : 0;
		});
	}

	private static void craft(PlayerEvent.ItemCraftedEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			var stack = event.getCrafting();
			advance(player, Kind.CRAFT, goal -> matches(stack, goal.target()) ? stack.getCount() : 0);
		}
	}

	private static void mine(BlockEvent.BreakEvent event) {
		if (!event.isCanceled() && event.getPlayer() instanceof ServerPlayer player) {
			String id = BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()).toString();
			advance(player, Kind.BREAK, goal -> id.equals(goal.target()) ? 1 : 0);
		}
	}

	private static void kill(LivingDeathEvent event) {
		if (!event.isCanceled() && event.getSource().getEntity() instanceof ServerPlayer player) {
			String id = BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntity().getType()).toString();
			advance(player, Kind.KILL, goal -> id.equals(goal.target()) ? 1 : 0);
		}
	}

	/** Integration point for other server-side mechanics. Call on the server thread after verifying the event. */
	public static void signal(ServerPlayer player, ResourceLocation key, int amount) {
		String id = key.toString();
		advance(player, Kind.SIGNAL, goal -> id.equals(goal.target()) ? amount : 0);
	}

	private static void advance(ServerPlayer player, Kind kind, ToIntFunction<Goal> amount) {
		if (player instanceof FakePlayer || player.isSpectator()) {
			return;
		}
		var data = QuestData.get(player.server);
		String id = player.getStringUUID();
		if (data.ready() && data.book().advance(data.ledger().progress(id), kind, amount)) {
			data.changed(id);
		}
	}

	private static boolean matches(ItemStack stack, String target) {
		if (stack.isEmpty()) {
			return false;
		}
		if (target.startsWith("#")) {
			return stack.is(ItemTags.create(ResourceLocation.parse(target.substring(1))));
		}
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(target);
	}

	/** Count main-inventory stacks, or consume at most the explicitly confirmed number of matching items. */
	public static int inventory(ServerPlayer player, Goal goal, int consume) {
		int count = 0;
		var inventory = player.getInventory();
		String target = goal.target();
		boolean tagged = target.startsWith("#");
		ResourceLocation id = ResourceLocation.parse(tagged ? target.substring(1) : target);
		var tag = tagged ? ItemTags.create(id) : null;
		for (int slot = 0; slot < inventory.items.size(); slot++) {
			ItemStack stack = inventory.items.get(slot);
			if (!stack.isEmpty() && (tagged ? stack.is(tag) : id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())))) {
				if (consume <= 0) {
					count += stack.getCount();
				} else {
					count += inventory.removeItem(slot, Math.min(consume - count, stack.getCount())).getCount();
					if (count == consume) {
						break;
					}
				}
			}
		}
		if (consume > 0 && count > 0) {
			inventory.setChanged();
			player.containerMenu.broadcastChanges();
		}
		return count;
	}
}
