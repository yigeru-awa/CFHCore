package com.onehumanawa.cfhcore.content.slate.core.stats;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

public final class StatsLink {
   public static final String EXTRA_AFK_TICKS = "afk_ticks";
   public static final String EXTRA_FIRST_SEEN_MS = "first_seen_ms";
   public static final String EXTRA_LAST_SEEN_MS = "last_seen_ms";
   public static final String EXTRA_SESSIONS = "sessions";
   public static final String ALL = "*";
   private static final List<StatsLink.Provider> PROVIDERS = new CopyOnWriteArrayList<>();
   @Nullable
   private static volatile UUID focus;

   public static String key(String type, String value) {
      return type + "|" + value;
   }

   public static String total(String type) {
      return key(type, "*");
   }

   public static void provide(StatsLink.Provider provider) {
      PROVIDERS.add(provider);
   }

   public static Optional<StatsLink.Provider> provider() {
      for (StatsLink.Provider p : PROVIDERS) {
         if (p.available()) {
            return Optional.of(p);
         }
      }

      return Optional.empty();
   }

   public static void focus(@Nullable UUID player) {
      focus = player;
   }

   @Nullable
   public static UUID takeFocus() {
      UUID f = focus;
      focus = null;
      return f;
   }

   private StatsLink() {
   }

   public static record Board(String key, List<StatsLink.Row> rows, int total, @Nullable StatsLink.Row self) {
   }

   public static record PlayerRef(UUID id, String name, boolean online) {
   }

   public interface Provider {
      boolean available();

      void players(Consumer<List<StatsLink.PlayerRef>> var1);

      void stats(UUID var1, Consumer<Optional<StatsLink.Snapshot>> var2);

      void board(String var1, int var2, int var3, Consumer<StatsLink.Board> var4);

      default boolean ranksTotals() {
         return false;
      }
   }

   public static record Row(UUID player, String name, long value, int rank) {
   }

   public static record Snapshot(UUID player, String name, Map<String, Long> stats, Map<String, Long> extras, long atMs) {
      public long stat(String key) {
         return this.stats.getOrDefault(key, 0L);
      }

      public long extra(String key) {
         return this.extras.getOrDefault(key, 0L);
      }
   }
}
