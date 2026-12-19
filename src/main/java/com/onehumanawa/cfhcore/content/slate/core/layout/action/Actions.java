package com.onehumanawa.cfhcore.content.slate.core.layout.action;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Actions {
   private static final Map<String, ActionType> TYPES = Collections.synchronizedMap(new LinkedHashMap<>());

   public static void register(ActionType type) {
      if (TYPES.putIfAbsent(type.id(), type) != null) {
         Slate.LOGGER.warn("[Slate] action {} registered twice; keeping the first", type.id());
      }
   }

   public static Optional<ActionType> get(String id) {
      return Optional.ofNullable(TYPES.get(id));
   }

   public static List<ActionType> all() {
      synchronized (TYPES) {
         return List.copyOf(TYPES.values());
      }
   }

   public static void run(String id, Map<String, String> args) {
      ActionType t = TYPES.get(id);
      if (t == null) {
         Slate.LOGGER.warn("[Slate] unknown action {}", id);
      } else {
         try {
            t.run(args == null ? Map.of() : args);
         } catch (Exception var4) {
            Slate.LOGGER.error("[Slate] action {} failed", id, var4);
         }
      }
   }

   private Actions() {
   }
}
