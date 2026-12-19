package com.onehumanawa.cfhcore.content.slate.teams.neoforge;

import com.onehumanawa.cfhcore.content.slate.core.module.Modules;
import com.onehumanawa.cfhcore.content.slate.teams.SlateTeams;
import com.onehumanawa.cfhcore.content.slate.teams.server.TeamCommands;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

// CFH: Bootstrapped by CFHCore.
public final class SlateTeamsNeoForge {
   public SlateTeamsNeoForge(IEventBus modBus, ModContainer container) {
      Modules.register(SlateTeams.MODULE);
      NeoForge.EVENT_BUS.addListener(EventPriority.LOW, RegisterCommandsEvent.class, e -> TeamCommands.register(e.getDispatcher()));
      NeoTeamsProtection.register();
   }
}
