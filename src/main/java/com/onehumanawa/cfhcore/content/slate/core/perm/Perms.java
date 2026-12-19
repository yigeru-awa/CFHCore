package com.onehumanawa.cfhcore.content.slate.core.perm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class Perms {
   @Nullable
   private static volatile Perms.Resolver resolver;
   private static final Map<String, Perms.Node> NODES = new ConcurrentHashMap<>();
   private static final Set<String> DECLARED = ConcurrentHashMap.newKeySet();

   public static void install(@Nullable Perms.Resolver r) {
      resolver = r;
   }

   public static boolean installed() {
      return resolver != null;
   }

   public static Perms.Node declare(String id, int defaultLevel) {
      return put(new Perms.Node(id, clampLevel(defaultLevel), false, 0));
   }

   public static Perms.Node declareNumber(String id, int defaultNumber) {
      return put(new Perms.Node(id, 0, true, defaultNumber));
   }

   private static synchronized Perms.Node put(Perms.Node node) {
      Perms.Node old = NODES.get(node.id());
      if (old != null && DECLARED.contains(node.id())) {
         return old;
      } else {
         NODES.put(node.id(), node);
         DECLARED.add(node.id());
         return node;
      }
   }

   public static List<Perms.Node> declared() {
      List<Perms.Node> out = new ArrayList<>(NODES.values());
      out.sort(Comparator.comparing(Perms.Node::id));
      return out;
   }

   @Nullable
   public static Perms.Node node(String id) {
      return NODES.get(id);
   }

   public static boolean isDeclared(String id) {
      return DECLARED.contains(id);
   }

   private static int clampLevel(int level) {
      return Math.max(0, Math.min(4, level));
   }

   public static boolean has(ServerPlayer player, String node, int fallbackLevel) {
      if (!NODES.containsKey(node)) {
         NODES.putIfAbsent(node, new Perms.Node(node, clampLevel(fallbackLevel), false, 0));
      }

      Perms.Resolver r = resolver;
      if (r != null) {
         Boolean b = r.has(player, node);
         if (b != null) {
            return b;
         }
      }

      return fallbackLevel <= 0 || player.hasPermissions(fallbackLevel);
   }

   public static boolean has(CommandSourceStack source, String node, int fallbackLevel) {
      ServerPlayer p = source.getPlayer();
      return p != null ? has(p, node, fallbackLevel) : fallbackLevel <= 0 || source.hasPermission(fallbackLevel);
   }

   public static boolean has(ServerPlayer player, Perms.Node node) {
      return has(player, node.id(), node.defaultLevel());
   }

   public static boolean has(CommandSourceStack source, Perms.Node node) {
      return has(source, node.id(), node.defaultLevel());
   }

   public static int number(ServerPlayer player, String node, int fallback) {
      if (!NODES.containsKey(node)) {
         NODES.putIfAbsent(node, new Perms.Node(node, 0, true, fallback));
      }

      Perms.Resolver r = resolver;
      if (r != null) {
         Integer n = r.number(player, node);
         if (n != null) {
            return n;
         }
      }

      return fallback;
   }

   public static int number(ServerPlayer player, Perms.Node node) {
      return number(player, node.id(), node.defaultNumber());
   }

   private Perms() {
   }

   public static record Node(String id, int defaultLevel, boolean number, int defaultNumber) {
      public String module() {
         int dot = this.id.indexOf(46);
         return dot < 0 ? this.id : this.id.substring(0, dot);
      }

      public String path() {
         int dot = this.id.indexOf(46);
         return dot < 0 ? "" : this.id.substring(dot + 1);
      }

      public String descriptionKey() {
         return this.module() + ".perm." + this.path();
      }
   }

   public interface Resolver {
      @Nullable
      Boolean has(ServerPlayer var1, String var2);

      @Nullable
      default Integer number(ServerPlayer player, String node) {
         return null;
      }

      @Nullable
      default Boolean hasOffline(UUID player, String node) {
         return null;
      }
   }
}
