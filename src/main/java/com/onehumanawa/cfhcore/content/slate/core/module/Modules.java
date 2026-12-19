package com.onehumanawa.cfhcore.content.slate.core.module;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.Actions;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Modules {
   private static final Map<String, SlateModule> MODULES = Collections.synchronizedMap(new LinkedHashMap<>());
   private static final List<SlateModule> CLIENT_INITIALISED = new ArrayList<>();

   public static void register(SlateModule module) {
      Slate.init();
      if (MODULES.putIfAbsent(module.id(), module) == null) {
         Slate.LOGGER.info("[Slate] module {} ({})", module.id(), module.displayName().getString());
         module.init();

         for (ActionType action : module.actions()) {
            Actions.register(action);
         }

         if (SlatePlatform.get().isClient()) {
            module.initClient();
            synchronized (CLIENT_INITIALISED) {
               CLIENT_INITIALISED.add(module);
            }
         }
      }
   }

   public static boolean isLoaded(String id) {
      return MODULES.containsKey(id);
   }

   public static Optional<SlateModule> get(String id) {
      return Optional.ofNullable(MODULES.get(id));
   }

   public static List<SlateModule> all() {
      synchronized (MODULES) {
         return List.copyOf(MODULES.values());
      }
   }

   private Modules() {
   }
}
